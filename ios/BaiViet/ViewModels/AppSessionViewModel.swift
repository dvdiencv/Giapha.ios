import BaiVietCore
import Combine
import FirebaseAuth
import FirebaseCore
import FirebaseFirestore
import Foundation
import SwiftUI

public enum AuthSessionState: Equatable {
    case checking
    case unauthenticated
    case offlineGuest
    case authenticated(uid: String, email: String, displayName: String)
}

public enum AppNavTab: String, CaseIterable, Hashable {
    case lobby
    case friends
    case rankings
    case quests
    case profile
}

public enum GameRoute: Hashable {
    case mainTabs
    case playerDetail
    case notifications
    case waitingRoom(roomId: String)
    case gameTable
}

@MainActor
public final class AppSessionViewModel: ObservableObject {
    public let repository = CardGameFirestoreRepository()
    public let prefs = LocalPreferencesStore()

    @Published public var authState: AuthSessionState = .checking
    @Published public var selectedTab: AppNavTab = .lobby
    @Published public var navigationPath: [GameRoute] = []

    @Published public var languageCode: String
    @Published public var userAccount: UserAccount?
    @Published public var myProfile: PublicProfile?
    @Published public var leaderboard: [PublicProfile] = []
    @Published public var matchLogs: [MatchLog] = []
    @Published public var opponents: [OpponentRecord] = []
    @Published public var missionLogs: [MissionLog] = []
    @Published public var friendRequests: [FriendRequestRecord] = []
    @Published public var roomInvites: [RoomInviteRecord] = []
    @Published public var publicRooms: [GameRoom] = []
    @Published public var myRooms: [GameRoom] = []
    @Published public var createdRooms: [GameRoom] = []
    @Published public var activeRoom: GameRoom?
    @Published public var roomMessages: [RoomMessage] = []
    @Published public var globalConfig: GlobalGameConfig = GlobalGameConfig()

    @Published public var tableState: GameTableState?
    @Published public var selectedCardIds: Set<String> = []
    @Published public var baCayRevealedIds: Set<String> = []
    @Published public var showTableChat: Bool = false
    @Published public var showBeginnerGuide: Bool = false
    @Published public var isSubmittingOnlineMove: Bool = false

    @Published public var authBusy: Bool = false
    @Published public var authError: String?
    @Published public var toastMessage: String?
    @Published public var activeRoomConflict: GameRoom?

    // Admin dialog state
    @Published public var showAdminPasswordPrompt: Bool = false
    @Published public var showAdminPanel: Bool = false

    private var authHandle: AuthStateDidChangeListenerHandle?
    private var globalListeners: [ListenerRegistration] = []
    private var activeRoomListener: ListenerRegistration?
    private var roomMessagesListener: ListenerRegistration?
    private var botTask: Task<Void, Never>?
    private var toastTask: Task<Void, Never>?
    private var matchStartDate: Date = Date()
    private var recordedWinnerMatchKey: String?
    private var activeRoomIdWatched: String?

    public var strings: AppStrings {
        AppStrings.forLanguage(languageCode)
    }

    public var isFirebaseConfigured: Bool {
        GoogleAuthCoordinator.shared.isFirebaseConfigured
    }

    public var currentUid: String? {
        if case let .authenticated(uid, _, _) = authState {
            return uid
        }
        return nil
    }

    public var currentEmail: String {
        if case let .authenticated(_, email, _) = authState {
            return email
        }
        return ""
    }

    public var activeJoinedRoom: GameRoom? {
        guard let uid = currentUid else { return nil }
        return myRooms.first(where: { $0.memberUids.contains(uid) })
    }

    public var combinedRooms: [GameRoom] {
        var map: [String: GameRoom] = [:]
        for r in publicRooms + myRooms + createdRooms {
            if !r.isEmptyAndExpired() {
                map[r.id] = r
            }
        }
        return map.values.sorted { ($0.updatedAt ?? .distantPast) > ($1.updatedAt ?? .distantPast) }
    }

    public var incomingPendingFriendRequests: [FriendRequestRecord] {
        guard let uid = currentUid else { return [] }
        return friendRequests.filter { $0.toUid == uid && $0.status == "pending" }
    }

    public var incomingPendingRoomInvites: [RoomInviteRecord] {
        guard let uid = currentUid else { return [] }
        return roomInvites.filter { $0.toUid == uid && $0.status == "pending" }
    }

    public var pendingNotificationBadgeCount: Int {
        incomingPendingFriendRequests.count + incomingPendingRoomInvites.count
    }

    public init() {
        self.languageCode = prefs.preferredLanguage
        GoogleAuthCoordinator.shared.configureFirebaseIfAvailable()
        startAuthObservation()
    }

    deinit {
        if let authHandle, FirebaseApp.app() != nil {
            Auth.auth().removeStateDidChangeListener(authHandle)
        }
    }

    private func startAuthObservation() {
        guard GoogleAuthCoordinator.shared.isFirebaseConfigured else {
            authState = .unauthenticated
            return
        }
        if let user = Auth.auth().currentUser {
            handleSignedInFirebaseUser(user)
        } else {
            authState = .unauthenticated
        }
        authHandle = Auth.auth().addStateDidChangeListener { [weak self] _, user in
            Task { @MainActor in
                guard let self else { return }
                if let user {
                    self.handleSignedInFirebaseUser(user)
                } else if case .offlineGuest = self.authState {
                    // Preserve offline guest session if user chose guest mode
                } else {
                    self.clearSignedInSession()
                    self.authState = .unauthenticated
                }
            }
        }
    }

    private func handleSignedInFirebaseUser(_ user: FirebaseAuth.User) {
        let uid = user.uid
        let email = user.email ?? ""
        let name = user.displayName ?? "Người chơi"
        let alreadySame = currentUid == uid
        authState = .authenticated(uid: uid, email: email, displayName: name)
        guard !alreadySame else { return }

        attachGlobalListeners(uid: uid)
        Task {
            try? await repository.ensureUserInitialized(
                displayName: name,
                email: email,
                preferredLanguage: languageCode
            )
            // Restore if already in a table
            if let joined = await repository.findActiveJoinedRoom(userId: uid) {
                enterRoom(roomId: joined.id, preferGameTable: joined.status == "playing" || joined.status == "finished")
            }
        }
    }

    private func clearSignedInSession() {
        botTask?.cancel()
        botTask = nil
        globalListeners.forEach { $0.remove() }
        globalListeners.removeAll()
        activeRoomListener?.remove()
        activeRoomListener = nil
        roomMessagesListener?.remove()
        roomMessagesListener = nil
        activeRoomIdWatched = nil
        userAccount = nil
        myProfile = nil
        leaderboard = []
        matchLogs = []
        opponents = []
        missionLogs = []
        friendRequests = []
        roomInvites = []
        publicRooms = []
        myRooms = []
        createdRooms = []
        activeRoom = nil
        roomMessages = []
        tableState = nil
        navigationPath = []
    }

    private func attachGlobalListeners(uid: String) {
        globalListeners.forEach { $0.remove() }
        globalListeners.removeAll()

        if let l = repository.observeUserAccount(userId: uid, onChange: { [weak self] acc in
            Task { @MainActor in
                guard let self else { return }
                self.userAccount = acc
                if let lang = acc?.language, lang != self.languageCode {
                    self.languageCode = lang
                    self.prefs.preferredLanguage = lang
                }
            }
        }) { globalListeners.append(l) }

        if let l = repository.observePublicProfile(userId: uid, onChange: { [weak self] p in
            Task { @MainActor in self?.myProfile = p }
        }) { globalListeners.append(l) }

        if let l = repository.observeLeaderboard(onChange: { [weak self] list in
            Task { @MainActor in self?.leaderboard = list }
        }) { globalListeners.append(l) }

        if let l = repository.observeMatchLogs(userId: uid, onChange: { [weak self] list in
            Task { @MainActor in self?.matchLogs = list }
        }) { globalListeners.append(l) }

        if let l = repository.observeOpponents(userId: uid, onChange: { [weak self] list in
            Task { @MainActor in self?.opponents = list }
        }) { globalListeners.append(l) }

        if let l = repository.observeMissionLogs(userId: uid, onChange: { [weak self] list in
            Task { @MainActor in self?.missionLogs = list }
        }) { globalListeners.append(l) }

        if let l = repository.observeFriendRequests(userId: uid, onChange: { [weak self] list in
            Task { @MainActor in self?.friendRequests = list }
        }) { globalListeners.append(l) }

        if let l = repository.observeRoomInvites(userId: uid, onChange: { [weak self] list in
            Task { @MainActor in self?.roomInvites = list }
        }) { globalListeners.append(l) }

        if let l = repository.observePublicRooms(onChange: { [weak self] list in
            Task { @MainActor in self?.publicRooms = list }
        }) { globalListeners.append(l) }

        if let l = repository.observeMyRooms(userId: uid, onChange: { [weak self] list in
            Task { @MainActor in self?.myRooms = list }
        }) { globalListeners.append(l) }

        if let l = repository.observeCreatedRooms(userId: uid, onChange: { [weak self] list in
            Task { @MainActor in self?.createdRooms = list }
        }) { globalListeners.append(l) }

        if let l = repository.observeGlobalGameConfig(onChange: { [weak self] cfg in
            Task { @MainActor in self?.globalConfig = cfg }
        }) { globalListeners.append(l) }
    }

    // MARK: - Auth Actions

    public func signInWithGoogle() {
        authError = nil
        authBusy = true
        Task {
            do {
                let res = try await GoogleAuthCoordinator.shared.signInWithGoogle()
                handleSignedInFirebaseUser(res.user)
            } catch {
                authError = error.localizedDescription
            }
            authBusy = false
        }
    }

    public func enterOfflineGuestMode() {
        clearSignedInSession()
        authState = .offlineGuest
    }

    public func signOut() {
        GoogleAuthCoordinator.shared.signOut()
        clearSignedInSession()
        authState = .unauthenticated
    }

    // MARK: - Toast & Preferences

    public func showToast(_ message: String) {
        toastTask?.cancel()
        toastMessage = message
        toastTask = Task {
            try? await Task.sleep(nanoseconds: 2_800_000_000)
            if !Task.isCancelled {
                toastMessage = nil
            }
        }
    }

    public func setLanguage(_ code: String) {
        let normalized = code == "en" ? "en" : "vi"
        languageCode = normalized
        prefs.preferredLanguage = normalized
        if currentUid != nil {
            let notif = userAccount?.notificationsEnabled ?? prefs.notificationsEnabled
            Task { try? await repository.updateUserPreferences(language: normalized, notificationsEnabled: notif) }
        }
    }

    public func setNotificationsEnabled(_ enabled: Bool) {
        prefs.notificationsEnabled = enabled
        if enabled {
            Task { _ = await NotificationHelper.shared.requestPermissionIfNeeded() }
        }
        if currentUid != nil {
            Task { try? await repository.updateUserPreferences(language: languageCode, notificationsEnabled: enabled) }
        }
    }

    public func sendTestNotification() {
        let enabled = userAccount?.notificationsEnabled ?? prefs.notificationsEnabled
        NotificationHelper.shared.sendLocalNotification(
            title: strings.appName,
            body: strings.isVietnamese
                ? "Thông báo Bài Việt đang hoạt động! Sẵn sàng chia bài."
                : "Bai Viet alerts are active! Ready to deal.",
            enabled: enabled
        )
        showToast(strings.isVietnamese ? "Đã gửi thông báo thử!" : "Test alert sent!")
    }

    public func saveProfile(
        displayName: String,
        avatarId: String,
        frameId: String,
        titleId: String,
        showOnLeaderboard: Bool
    ) {
        Task {
            do {
                try await repository.updateProfileCustomization(
                    displayName: displayName,
                    avatarId: avatarId,
                    frameId: frameId,
                    titleId: titleId,
                    showOnLeaderboard: showOnLeaderboard
                )
                showToast(strings.isVietnamese ? "Đã lưu hồ sơ!" : "Profile saved!")
            } catch {
                showToast(error.localizedDescription)
            }
        }
    }

    // MARK: - Missions & Events

    public func syncNow() {
        Task {
            try? await repository.syncRankPromotionProgress()
            _ = try? await repository.resetDailyMissionsIfNewDay()
            showToast(strings.isVietnamese ? "Đã đồng bộ dữ liệu!" : "Cloud data synced!")
        }
    }

    public func claimDailyCheckIn() {
        Task {
            do {
                try await repository.claimDailyCheckIn()
                showToast(strings.isVietnamese ? "Nhận +25 điểm Điểm Danh!" : "Claimed +25 Check-in pts!")
            } catch {
                showToast(error.localizedDescription)
            }
        }
    }

    public func claimDailyMission(_ def: DailyMissionDef) {
        Task {
            do {
                try await repository.claimDailyMission(missionId: def.id, rewardPoints: def.rewardPoints)
                showToast("+\(def.rewardPoints) pts!")
            } catch {
                showToast(error.localizedDescription)
            }
        }
    }

    public func claimHolidayEvent(_ def: HolidayEventDef) {
        Task {
            do {
                try await repository.claimHolidayEvent(eventId: def.id, rewardPoints: def.rewardPoints)
                showToast("+\(def.rewardPoints) pts!")
            } catch {
                showToast(error.localizedDescription)
            }
        }
    }

    public func claimRankUpMission(_ def: RankUpMissionDef) {
        Task {
            do {
                try await repository.claimRankUpMission(missionId: def.id)
                showToast("+\(def.rewardPoints) pts!")
            } catch {
                showToast(error.localizedDescription)
            }
        }
    }

    // MARK: - Friends & Notifications

    public func sendFriendRequest(to target: PublicProfile) {
        guard let me = myProfile else { return }
        Task {
            do {
                let status = try await repository.sendFriendRequest(myProfile: me, targetProfile: target)
                switch status {
                case "already_friends": showToast(strings.alreadyFriendsToast)
                case "already_pending": showToast(strings.alreadyPendingToast)
                default: showToast(strings.friendInviteSentToast)
                }
            } catch {
                showToast(error.localizedDescription)
            }
        }
    }

    public func respondToFriendRequest(_ req: FriendRequestRecord, accept: Bool) {
        Task {
            do {
                try await repository.respondToFriendRequest(requestId: req.id, accept: accept)
                showToast(accept ? strings.friendAcceptedToast : strings.friendDeclinedToast)
            } catch {
                showToast(error.localizedDescription)
            }
        }
    }

    public func removeFriendOrCancel(_ requestId: String) {
        Task {
            do {
                try await repository.removeFriendOrCancelRequest(requestId: requestId)
                showToast(strings.friendRemovedToast)
            } catch {
                showToast(error.localizedDescription)
            }
        }
    }

    public func acceptRoomInvite(_ inv: RoomInviteRecord) {
        guard let me = myProfile else { return }
        Task {
            do {
                let code = try await repository.acceptRoomInvite(invite: inv, profile: me)
                enterRoom(roomId: code, preferGameTable: false)
            } catch let err as AlreadyInRoomError {
                activeRoomConflict = err.room
            } catch {
                showToast(error.localizedDescription)
            }
        }
    }

    public func declineRoomInvite(_ inv: RoomInviteRecord) {
        Task {
            do {
                try await repository.declineRoomInvite(inviteId: inv.id)
                showToast(strings.notifInviteDeclinedToast)
            } catch {
                showToast(error.localizedDescription)
            }
        }
    }

    // MARK: - Rooms & Gameplay Orchestration

    public func createOnlineRoom(gameType: VietnameseGameType, visibility: String, maxPlayers: Int, betPoints: Int64) {
        guard let me = myProfile else { return }
        Task {
            do {
                let roomId = try await repository.createRoom(
                    gameType: gameType,
                    visibility: visibility,
                    maxPlayers: maxPlayers,
                    betPoints: betPoints,
                    profile: me
                )
                enterRoom(roomId: roomId, preferGameTable: false)
            } catch let err as AlreadyInRoomError {
                activeRoomConflict = err.room
            } catch {
                showToast(error.localizedDescription)
            }
        }
    }

    public func joinRoomByCode(_ code: String) {
        guard let me = myProfile else { return }
        Task {
            do {
                let roomId = try await repository.joinRoomByCode(roomCodeInput: code, profile: me)
                enterRoom(roomId: roomId, preferGameTable: false)
            } catch let err as AlreadyInRoomError {
                activeRoomConflict = err.room
            } catch {
                showToast(error.localizedDescription)
            }
        }
    }

    public func enterRoom(roomId: String, preferGameTable: Bool) {
        guard let uid = currentUid else { return }
        activeRoomListener?.remove()
        roomMessagesListener?.remove()
        activeRoomIdWatched = roomId

        activeRoomListener = repository.observeRoom(roomId: roomId) { [weak self] room in
            Task { @MainActor in
                guard let self else { return }
                self.activeRoom = room
                guard let room else {
                    self.tableState = nil
                    self.navigationPath.removeAll {
                        if case .waitingRoom = $0 { return true }
                        if case .gameTable = $0 { return true }
                        return false
                    }
                    return
                }
                if let parsedState = VietnameseCardEngine.fromFirestoreMap(room.rawGameState),
                   room.status == "playing" || room.status == "finished" {
                    let prevWinner = self.tableState?.winnerUid
                    self.updateOnlineTableStatePreservingOrder(parsedState)
                    if !self.navigationPath.contains(.gameTable) {
                        self.navigationPath = [.gameTable]
                    }
                    if prevWinner == nil && parsedState.winnerUid != nil {
                        self.handleMatchFinished(state: parsedState, room: room)
                    } else if parsedState.winnerUid == nil {
                        self.scheduleBotIfNeeded(for: parsedState, room: room)
                    }
                } else {
                    self.botTask?.cancel()
                    if self.navigationPath.contains(.gameTable) {
                        self.tableState = nil
                        self.navigationPath = [.waitingRoom(roomId: room.id)]
                    }
                }
            }
        }

        roomMessagesListener = repository.observeRoomMessages(roomId: roomId, currentUserId: uid) { [weak self] msgs in
            Task { @MainActor in
                self?.roomMessages = msgs
            }
        }

        if preferGameTable {
            navigationPath = [.gameTable]
        } else {
            navigationPath = [.waitingRoom(roomId: roomId)]
        }
    }

    private func updateOnlineTableStatePreservingOrder(_ next: GameTableState) {
        if let existing = tableState,
           existing.isOnline,
           let uid = currentUid,
           let existingPlayer = existing.players.first(where: { $0.uid == uid }),
           let nextIdx = next.players.firstIndex(where: { $0.uid == uid }) {
            let nextHand = next.players[nextIdx].hand
            if existingPlayer.hand.count == nextHand.count && Set(existingPlayer.hand.map(\.id)) == Set(nextHand.map(\.id)) {
                var merged = next
                merged.players[nextIdx].hand = existingPlayer.hand
                tableState = merged
                return
            }
        }
        tableState = next
    }

    public func addBotToActiveRoom() {
        guard let room = activeRoom else { return }
        Task {
            do { try await repository.addBotToRoom(room: room) }
            catch { showToast(error.localizedDescription) }
        }
    }

    public func removeBotFromActiveRoom(botUid: String) {
        guard let room = activeRoom else { return }
        Task {
            do { try await repository.removeBotFromRoom(room: room, botUid: botUid) }
            catch { showToast(error.localizedDescription) }
        }
    }

    public func sendRoomInvite(to player: PublicProfile) {
        guard let room = activeRoom, let me = myProfile else { return }
        Task {
            do {
                try await repository.sendRoomInvite(room: room, myProfile: me, player: player)
                showToast("\(strings.invitedSuccessPrefix) \(player.displayName)!")
            } catch {
                showToast(error.localizedDescription)
            }
        }
    }

    public func startOnlineMatch() {
        guard let room = activeRoom else { return }
        matchStartDate = Date()
        recordedWinnerMatchKey = nil
        selectedCardIds.removeAll()
        baCayRevealedIds.removeAll()
        Task {
            do {
                try await repository.startOnlineMatch(room: room)
            } catch {
                showToast(error.localizedDescription)
            }
        }
    }

    public func returnActiveRoomToWaiting() {
        guard let room = activeRoom else { return }
        Task {
            do {
                try await repository.returnRoomToWaiting(room: room)
            } catch {
                showToast(error.localizedDescription)
            }
        }
    }

    public func leaveActiveRoom(goToLobby: Bool = true) {
        botTask?.cancel()
        activeRoomListener?.remove()
        activeRoomListener = nil
        roomMessagesListener?.remove()
        roomMessagesListener = nil
        activeRoomIdWatched = nil
        let roomToLeave = activeRoom
        activeRoom = nil
        tableState = nil
        selectedCardIds.removeAll()
        baCayRevealedIds.removeAll()
        if goToLobby { navigationPath = [] }
        if let roomToLeave {
            Task { try? await repository.leaveRoom(room: roomToLeave) }
        }
    }

    public func deleteOwnRoom(_ room: GameRoom) {
        Task {
            do {
                try await repository.deleteRoom(room: room)
                showToast(strings.isVietnamese ? "Đã xóa bàn \(room.id)" : "Deleted table \(room.id)")
            } catch {
                showToast(error.localizedDescription)
            }
        }
    }

    public func sendRoomChatMessage(_ text: String) {
        guard let room = activeRoom, let me = myProfile else { return }
        Task {
            do {
                try await repository.sendRoomMessage(room: room, profile: me, text: text)
            } catch {
                showToast(error.localizedDescription)
            }
        }
    }

    // MARK: - Signed-In Offline vs Bot Match

    public func startSignedInBotMatch(gameType: VietnameseGameType, difficulty: BotDifficulty) {
        guard let uid = currentUid else { return }
        let name = myProfile?.displayName.isEmpty == false ? myProfile!.displayName : "Bạn"
        let avatar = myProfile?.avatarId ?? "lac_hong"
        let seeds: [TableSeatSeed] = [
            TableSeatSeed(uid: uid, name: name, avatarId: avatar, bot: false),
            TableSeatSeed(uid: "bot_1", name: "Minh Máy", avatarId: "rong_vang", bot: true),
            TableSeatSeed(uid: "bot_2", name: "Lan Máy", avatarId: "hoa_sen", bot: true),
            TableSeatSeed(uid: "bot_3", name: "Hùng Máy", avatarId: "tre_xanh", bot: true),
        ]
        botTask?.cancel()
        activeRoom = nil
        selectedCardIds.removeAll()
        baCayRevealedIds.removeAll()
        matchStartDate = Date()
        recordedWinnerMatchKey = nil
        let state = VietnameseCardEngine.createNewMatch(
            gameType: gameType,
            difficulty: difficulty,
            isOnline: false,
            seats: seeds
        )
        tableState = state
        navigationPath = [.gameTable]
        if state.winnerUid != nil {
            handleMatchFinished(state: state, room: nil)
        } else {
            scheduleBotIfNeeded(for: state, room: nil)
        }
    }

    public func toggleCardSelection(_ card: PlayingCard) {
        if selectedCardIds.contains(card.id) {
            selectedCardIds.remove(card.id)
        } else {
            selectedCardIds.insert(card.id)
        }
    }

    public func toggleBaCayPeek(_ card: PlayingCard) {
        if baCayRevealedIds.contains(card.id) {
            baCayRevealedIds.remove(card.id)
        } else {
            baCayRevealedIds.insert(card.id)
        }
    }

    public func moveSelectedCard(delta: Int) {
        guard let uid = currentUid, let state = tableState,
              selectedCardIds.count == 1,
              let selId = selectedCardIds.first,
              let player = state.players.first(where: { $0.uid == uid }),
              let card = player.hand.first(where: { $0.id == selId }) else { return }
        tableState = VietnameseCardEngine.movePlayerCard(state: state, uid: uid, card: card, delta: delta)
    }

    public func reorderCard(cardId: String, targetIndex: Int) {
        guard let uid = currentUid, let state = tableState else { return }
        tableState = VietnameseCardEngine.reorderPlayerCard(state: state, uid: uid, cardId: cardId, targetIndex: targetIndex)
    }

    public func sortMyHand() {
        guard let uid = currentUid, let state = tableState else { return }
        tableState = VietnameseCardEngine.sortPlayerHand(state: state, uid: uid)
    }

    public func playSelectedCards() {
        guard let uid = currentUid, let state = tableState, state.winnerUid == nil else { return }
        let current = state.players[state.currentTurnIndex]
        guard current.uid == uid else { return }
        let cards = current.hand.filter { selectedCardIds.contains($0.id) }
        guard !cards.isEmpty else { return }

        if state.gameType == .phom {
            guard cards.count == 1 else {
                showToast(strings.invalidMoveMsg)
                return
            }
            let next = VietnameseCardEngine.discardCardInPhom(state: state, card: cards[0])
            if next == state {
                showToast(strings.invalidMoveMsg)
                return
            }
            selectedCardIds.removeAll()
            applyTableTransition(next)
            return
        }

        let next = VietnameseCardEngine.playCards(state: state, cards: cards)
        if next == state {
            showToast(strings.invalidMoveMsg)
            return
        }
        selectedCardIds.removeAll()
        applyTableTransition(next)
    }

    public func passMyTurn() {
        guard let uid = currentUid, let state = tableState, state.winnerUid == nil else { return }
        guard state.players[state.currentTurnIndex].uid == uid else { return }
        let next = VietnameseCardEngine.passTurn(state)
        if next != state {
            selectedCardIds.removeAll()
            applyTableTransition(next)
        }
    }

    public func declareSam() {
        guard let uid = currentUid, let state = tableState else { return }
        let next = VietnameseCardEngine.declareSam(state: state, uid: uid)
        if next != state {
            applyTableTransition(next)
        }
    }

    public func drawPhomCard(eatDiscard: Bool) {
        guard let uid = currentUid, let state = tableState, state.players[state.currentTurnIndex].uid == uid else { return }
        let next = VietnameseCardEngine.drawCardInPhom(state: state, eatDiscard: eatDiscard)
        if next != state {
            applyTableTransition(next)
        }
    }

    public func layPhomMelds() {
        guard let uid = currentUid, let state = tableState, state.players[state.currentTurnIndex].uid == uid else { return }
        let selected = state.players[state.currentTurnIndex].hand.filter { selectedCardIds.contains($0.id) }
        var next = VietnameseCardEngine.layPhomMelds(state: state, uid: uid, selectedCards: selected)
        if next == state && !selected.isEmpty {
            next = VietnameseCardEngine.layPhomMelds(state: state, uid: uid, selectedCards: [])
        }
        if next != state {
            selectedCardIds.removeAll()
            applyTableTransition(next)
        } else {
            showToast(strings.invalidMoveMsg)
        }
    }

    public func attachSelectedToMeld(_ meldId: String) {
        guard let uid = currentUid, let state = tableState, state.players[state.currentTurnIndex].uid == uid else { return }
        let selected = state.players[state.currentTurnIndex].hand.filter { selectedCardIds.contains($0.id) }
        guard !selected.isEmpty else {
            showToast(strings.attachPhomHint)
            return
        }
        let next = VietnameseCardEngine.attachCardsToMeld(state: state, uid: uid, meldId: meldId, cardsToAttach: selected)
        if next != state {
            selectedCardIds.removeAll()
            applyTableTransition(next)
        } else {
            showToast(strings.invalidMoveMsg)
        }
    }

    public func revealBaCayCards() {
        guard let state = tableState, state.gameType == .baCay, state.winnerUid == nil else { return }
        baCayRevealedIds = Set(state.players.flatMap(\.hand).map(\.id))
        let next = VietnameseCardEngine.revealBaCay(state)
        applyTableTransition(next)
    }

    private func applyTableTransition(_ next: GameTableState) {
        if next.isOnline, let room = activeRoom {
            tableState = next
            isSubmittingOnlineMove = true
            Task {
                try? await repository.submitOnlineGameState(roomId: room.id, newState: next)
                isSubmittingOnlineMove = false
            }
            if next.winnerUid != nil {
                handleMatchFinished(state: next, room: room)
            } else {
                scheduleBotIfNeeded(for: next, room: room)
            }
        } else {
            tableState = next
            if next.winnerUid != nil {
                handleMatchFinished(state: next, room: nil)
            } else {
                scheduleBotIfNeeded(for: next, room: nil)
            }
        }
    }

    private func scheduleBotIfNeeded(for state: GameTableState, room: GameRoom?) {
        botTask?.cancel()
        guard state.winnerUid == nil, state.gameType != .baCay else { return }
        if let room, room.hostUid != currentUid { return }
        let current = state.players[state.currentTurnIndex]
        guard current.bot && current.finishRank == 0 else { return }

        botTask = Task { [weak self] in
            try? await Task.sleep(nanoseconds: 820_000_000)
            guard !Task.isCancelled, let self, let live = self.tableState, live.winnerUid == nil else { return }
            let liveCur = live.players[live.currentTurnIndex]
            guard liveCur.bot && liveCur.finishRank == 0 else { return }

            let next: GameTableState
            if live.gameType == .phom {
                if live.phomPhase == "DRAW" {
                    let shouldEat = VietnameseCardEngine.canEatTopDiscardInPhom(live) && live.difficulty != .easy
                    next = VietnameseCardEngine.drawCardInPhom(state: live, eatDiscard: shouldEat)
                } else {
                    next = VietnameseCardEngine.executeBotPhomPlayPhase(live)
                }
            } else {
                if let move = VietnameseCardEngine.chooseBotTienLenOrSamMove(live) {
                    next = VietnameseCardEngine.playCards(state: live, cards: move)
                } else {
                    next = VietnameseCardEngine.passTurn(live)
                }
            }
            if next != live {
                self.applyTableTransition(next)
            }
        }
    }

    private func handleMatchFinished(state: GameTableState, room: GameRoom?) {
        botTask?.cancel()
        guard let winnerUid = state.winnerUid, let uid = currentUid else { return }
        let key = "\(room?.id ?? "bot")_\(winnerUid)_\(state.turnCount)"
        guard recordedWinnerMatchKey != key else { return }
        recordedWinnerMatchKey = key

        let won = winnerUid == uid
        if !state.isOnline {
            Task { try? await repository.recordDailyMissionMatchProgress(won: won) }
            return
        }

        let betPts = room?.betPoints ?? 0
        let humanOpponents = state.players
            .filter { $0.uid != uid && !$0.bot }
            .map { (uid: $0.uid, name: $0.name, avatarId: $0.avatarId) }
        let allOpponents = state.players
            .filter { $0.uid != uid }
            .map { (uid: $0.uid, name: $0.name, avatarId: $0.avatarId) }
        let hasHuman = !humanOpponents.isEmpty
        let ptsDelta: Int64 = (!hasHuman || !won) ? 0 : (betPts > 0 ? betPts : Int64(state.gameType.pointsWin))
        let elapsed = max(Int64(Date().timeIntervalSince(matchStartDate)), 5)
        let summary = strings.isVietnamese ? state.summaryNoteVi : state.summaryNoteEn

        Task {
            if hasHuman {
                _ = try? await repository.recordMatchResult(
                    gameType: state.gameType,
                    mode: "ONLINE",
                    difficulty: state.difficulty,
                    won: won,
                    pointsDelta: ptsDelta,
                    opponents: allOpponents,
                    summaryNote: summary,
                    roundsPlayed: Int64(max(state.roundNumber, 1)),
                    durationSeconds: elapsed
                )
            } else {
                try? await repository.recordDailyMissionMatchProgress(won: won)
            }
        }

        let notifEnabled = userAccount?.notificationsEnabled ?? prefs.notificationsEnabled
        NotificationHelper.shared.sendLocalNotification(
            title: won ? strings.victory : strings.defeat,
            body: summary.isEmpty ? (won ? "+\(ptsDelta) pts" : strings.defeat) : summary,
            enabled: notifEnabled
        )
    }

    public func exitBotTableToLobby() {
        botTask?.cancel()
        tableState = nil
        selectedCardIds.removeAll()
        baCayRevealedIds.removeAll()
        navigationPath = []
    }

    // MARK: - Admin Global Config

    public func saveAdminRankRules(minWinRate: Int, minWinStreak: Int64, rankMinPoints: [String: Int64]) {
        Task {
            do {
                try await repository.saveGlobalRankConditions(
                    minWinRatePercent: minWinRate,
                    minWinStreak: minWinStreak,
                    rankMinPoints: rankMinPoints
                )
                showToast(strings.adminRankSavedMsg)
            } catch {
                showToast(error.localizedDescription)
            }
        }
    }

    public func addAdminCustomMission(_ def: DailyMissionDef) {
        Task {
            do {
                try await repository.addCustomDailyMission(def)
                showToast(strings.adminMissionAddedMsg)
            } catch {
                showToast(error.localizedDescription)
            }
        }
    }

    public func deleteAdminCustomMission(_ id: String) {
        Task {
            try? await repository.deleteCustomDailyMission(missionId: id)
        }
    }
}
