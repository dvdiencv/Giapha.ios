import Foundation

public struct AppStrings: Sendable {
    public let isVietnamese: Bool

    public let appName: String
    public let tagline: String
    public let signInWithGoogle: String
    public let googleSignInMissingConfig: String
    public let offlineVsBot: String
    public let authDisclaimer: String
    public let navPlay: String
    public let navFriends: String
    public let navSocial: String
    public let navRewards: String
    public let navProfile: String
    public let welcomeBack: String
    public let rankLabel: String
    public let selectGame: String
    public let playVsBot: String
    public let createOnlineRoom: String
    public let joinRoomByCode: String
    public let roomCodeHint: String
    public let join: String
    public let activeRooms: String
    public let emptyRooms: String
    public let roomStatusWaiting: String
    public let roomStatusPlaying: String
    public let roomStatusFinished: String
    public let swipeDeleteHint: String
    public let swipeDeleteBotHint: String
    public let removeBotLabel: String
    public let deleteRoom: String
    public let roomCreatorBadge: String
    public let betPointsLabel: String
    public let betPointsHint: String
    public let notificationsTitle: String
    public let notificationsBadgeDesc: String
    public let notifFilterAll: String
    public let notifFilterRoomInvites: String
    public let notifFilterFriendInvites: String
    public let notifFilterGameNews: String
    public let notifEmptyAll: String
    public let confirmBtn: String
    public let declineBtn: String
    public let notifRoomInviteDesc: String
    public let notifRoomDeletedBadge: String
    public let notifRoomDeletedMessage: String
    public let notifInviteDeclinedToast: String
    public let notifFriendInviteDesc: String
    public let gameNewsRankHeader: String
    public let gameNewsMissionHeader: String
    public let gameNewsEventHeader: String
    public let inviteFriendsBtn: String
    public let inviteDialogTitle: String
    public let inviteSearchHint: String
    public let inviteFriendsSection: String
    public let invitePublicSection: String
    public let inviteActionBtn: String
    public let invitedPendingBadge: String
    public let invitedSuccessPrefix: String
    public let inviteEmptySearch: String
    public let roomInviteNoteHint: String
    public let difficultyLabel: String
    public let publicRoom: String
    public let privateRoom: String
    public let maxPlayers: String
    public let createRoom: String
    public let createTableTitle: String
    public let playWithBotOption: String
    public let playWithBotDesc: String
    public let playWithFriendsOption: String
    public let playWithFriendsDesc: String
    public let startFriendTable: String
    public let cancel: String
    public let waitingPlayers: String
    public let addBot: String
    public let startMatch: String
    public let leaveRoom: String
    public let backToLobby: String
    public let dealCards: String
    public let playNow: String
    public let sortHand: String
    public let playCards: String
    public let passTurn: String
    public let drawCard: String
    public let eatCard: String
    public let layPhom: String
    public let attachPhomHint: String
    public let declareSam: String
    public let revealCards: String
    public let tapToPeek: String
    public let waitingHostRematch: String
    public let waitingRoomBtn: String
    public let newMatch: String
    public let victory: String
    public let defeat: String
    public let pointsEarned: String
    public let beginnerGuide: String
    public let quickChats: [String]
    public let chatPlaceholder: String
    public let send: String
    public let leaderboardTab: String
    public let leaderboardWeekly: String
    public let leaderboardAllTime: String
    public let friendsAndOpponentsTab: String
    public let matchHistoryTab: String
    public let friendsTitle: String
    public let friendsListTab: String
    public let findFriendsTab: String
    public let friendRequestsSection: String
    public let confirmedFriendsSection: String
    public let recentOpponentsSection: String
    public let otherPlayersSection: String
    public let findFriendHint: String
    public let addFriendBtn: String
    public let friendInviteSentBadge: String
    public let friendBadge: String
    public let unfriendBtn: String
    public let cancelInviteBtn: String
    public let emptyFriendsHint: String
    public let emptyFindFriendsHint: String
    public let friendInviteSentToast: String
    public let friendAcceptedToast: String
    public let friendDeclinedToast: String
    public let friendRemovedToast: String
    public let alreadyFriendsToast: String
    public let alreadyPendingToast: String
    public let weeklyLeaderboard: String
    public let opponentsHistory: String
    public let matchLogsTitle: String
    public let emptyMatches: String
    public let emptyOpponents: String
    public let dailyMissions: String
    public let missionsAndEventsTab: String
    public let missionHistoryTab: String
    public let dailyResetHint: String
    public let allDailyMissionsClaimed: String
    public let missionHistorySummaryTitle: String
    public let missionsCompletedLabel: String
    public let activeDaysLabel: String
    public let emptyMissionHistory: String
    public let unclaimedExpiredLabel: String
    public let dailyCheckIn: String
    public let dailyCheckInDesc: String
    public let holidayEvents: String
    public let rankPromotionMissions: String
    public let minorRankUpBadge: String
    public let majorRankUpBadge: String
    public let rankUpQualifiedBadge: String
    public let rankUpLockedPrevHint: String
    public let claim: String
    public let claimed: String
    public let settings: String
    public let profileCustomize: String
    public let displayNameLabel: String
    public let chooseAvatar: String
    public let pickPhotoFromDevice: String
    public let takePhoto: String
    public let cameraPermissionDenied: String
    public let photoLoadError: String
    public let avatarUpdatedHint: String
    public let chooseFrame: String
    public let chooseTitle: String
    public let showOnLeaderboard: String
    public let saveProfile: String
    public let languageLabel: String
    public let notificationsLabel: String
    public let notificationsDesc: String
    public let testNotification: String
    public let cloudSyncTitle: String
    public let syncedAll: String
    public let pendingSyncPrefix: String
    public let syncNow: String
    public let signOut: String
    public let offlineModeNotice: String
    public let close: String
    public let roomCodeLabel: String
    public let copyCodeSuccess: String
    public let invalidMoveMsg: String
    public let winsLabel: String
    public let matchesLabel: String
    public let chatTab: String
    public let editProfileDesc: String
    public let activeRoomGuardTitle: String
    public let activeRoomGuardBody: String
    public let stayAndEnterTableBtn: String
    public let leaveTableToChooseBtn: String
    public let moveLeft: String
    public let moveRight: String
    public let rankProgressLabel: String
    public let rankCriteriaTitle: String
    public let rankReqPoints: String
    public let rankReqWinRate: String
    public let rankReqWinStreak: String
    public let rankSeqWaitPrevStep: String
    public let maxRankLabel: String
    public let playerDetailTitle: String
    public let rankConditionsMetLabel: String
    public let titleLabel: String
    public let winRateChartTitle: String
    public let lossesLabel: String
    public let personalMatchHistoryTitle: String
    public let tableColTime: String
    public let tableColGame: String
    public let tableColCoPlayers: String
    public let tableColResult: String
    public let tableColPoints: String
    public let incompleteMissionsSectionTitle: String
    public let newMissionsSectionTitle: String
    public let currentRankUpMissionTitle: String
    public let noIncompleteMissionsHint: String
    public let noNewMissionsHint: String
    public let viewMoreHistory: String
    public let coPlayerAccountTitle: String
    public let playerIdLabel: String
    public let copyIdSuccess: String
    public let sendFriendRequestBtn: String
    public let botOpponentNoProfileNote: String
    public let adminPasswordTitle: String
    public let adminPasswordDesc: String
    public let adminPasswordHint: String
    public let adminUnlock: String
    public let adminWrongPassword: String
    public let adminPanelTitle: String
    public let adminMissionsTab: String
    public let adminRankTab: String
    public let adminMissionTitleViHint: String
    public let adminMissionTitleEnHint: String
    public let adminMissionMetricLabel: String
    public let adminMetricGames: String
    public let adminMetricWins: String
    public let adminMetricChats: String
    public let adminMissionTargetHint: String
    public let adminMissionRewardHint: String
    public let adminDifficultyLabel: String
    public let adminAddMissionBtn: String
    public let adminCustomMissionsHeader: String
    public let adminNoCustomMissions: String
    public let adminMinWinRateHint: String
    public let adminMinWinStreakHint: String
    public let adminRankThresholdsHeader: String
    public let adminSaveRankBtn: String
    public let adminResetDefaultsBtn: String
    public let adminMissionAddedMsg: String
    public let adminRankSavedMsg: String

    public static let vi = AppStrings(
        isVietnamese: true,
        appName: "Bài Việt",
        tagline: "Tinh hoa bài lá Việt Nam • Chơi cùng bạn bè & AI",
        signInWithGoogle: "Đăng nhập bằng Google",
        googleSignInMissingConfig: "Chưa có file cấu hình GoogleService-Info.plist cho iOS. Bạn vẫn có thể chơi Ngoại tuyến với Máy ngay!",
        offlineVsBot: "Chơi Ngoại Tuyến với Máy",
        authDisclaimer: "Điểm số dùng để xếp hạng vui, không quy đổi tiền thật.",
        navPlay: "Sới Bài",
        navFriends: "Bạn Bè",
        navSocial: "Xếp Hạng",
        navRewards: "Nhiệm Vụ",
        navProfile: "Cài Đặt",
        welcomeBack: "Xin chào",
        rankLabel: "Hạng",
        selectGame: "Chọn Trò Chơi",
        playVsBot: "Đấu với Máy",
        createOnlineRoom: "Tạo Bàn Bạn Bè",
        joinRoomByCode: "Vào Bàn Bằng Mã",
        roomCodeHint: "Nhập mã bàn (vd: BV4821)",
        join: "Vào Bàn",
        activeRooms: "Bàn Chơi Đang Mở",
        emptyRooms: "Chưa có bàn nào đang chờ. Hãy tạo bàn mới!",
        roomStatusWaiting: "Đang chờ",
        roomStatusPlaying: "Đang chơi",
        roomStatusFinished: "Vừa xong",
        swipeDeleteHint: "Vuốt sang trái để xóa bàn",
        swipeDeleteBotHint: "Vuốt máy sang trái để gỡ khỏi bàn",
        removeBotLabel: "Gỡ máy",
        deleteRoom: "Xóa",
        roomCreatorBadge: "Của bạn",
        betPointsLabel: "Cược",
        betPointsHint: "Điểm cược thắng ván (0–1000)",
        notificationsTitle: "Thông Báo",
        notificationsBadgeDesc: "Xem thông báo lời mời và tin tức",
        notifFilterAll: "Tất cả",
        notifFilterRoomInvites: "Mời vào bàn",
        notifFilterFriendInvites: "Kết bạn",
        notifFilterGameNews: "Tin tức",
        notifEmptyAll: "Hiện chưa có thông báo nào.",
        confirmBtn: "Xác nhận",
        declineBtn: "Từ chối",
        notifRoomInviteDesc: "đã mời bạn vào bàn chơi",
        notifRoomDeletedBadge: "Bàn đã bị xóa",
        notifRoomDeletedMessage: "Bàn đã bị xóa.",
        notifInviteDeclinedToast: "Đã từ chối lời mời vào bàn.",
        notifFriendInviteDesc: "muốn kết bạn với bạn",
        gameNewsRankHeader: "Quy tắc thăng hạng mới",
        gameNewsMissionHeader: "Nhiệm vụ mới từ hệ thống",
        gameNewsEventHeader: "Sự kiện đang diễn ra",
        inviteFriendsBtn: "Mời Bạn",
        inviteDialogTitle: "Mời người chơi vào bàn",
        inviteSearchHint: "Tìm tên hoặc ID (vd: BV...)...",
        inviteFriendsSection: "Bạn Bè",
        invitePublicSection: "Người chơi khác",
        inviteActionBtn: "Mời",
        invitedPendingBadge: "Đã mời",
        invitedSuccessPrefix: "Đã gửi lời mời tới",
        inviteEmptySearch: "Không tìm thấy người chơi phù hợp.",
        roomInviteNoteHint: "Nếu người chơi chưa vào bàn bạn vẫn có thể nhấn Bắt đầu và thêm Máy hoặc đánh ngay.",
        difficultyLabel: "Độ khó AI",
        publicRoom: "Công khai",
        privateRoom: "Riêng tư (chỉ mã bàn)",
        maxPlayers: "Số người tối đa",
        createRoom: "Tạo Bàn",
        createTableTitle: "Tạo Bàn Chơi",
        playWithBotOption: "Chơi với Máy",
        playWithBotDesc: "Luyện tập ngoại tuyến cùng bot AI",
        playWithFriendsOption: "Chơi cùng Bạn Bè",
        playWithFriendsDesc: "Mở bàn trực tuyến có mã mời & cược điểm",
        startFriendTable: "Mở Bàn Bạn Bè",
        cancel: "Hủy",
        waitingPlayers: "Người Chơi Trong Bàn",
        addBot: "Thêm Máy",
        startMatch: "Bắt Đầu Ván",
        leaveRoom: "Rời Bàn",
        backToLobby: "Về Sới Bài",
        dealCards: "Chia Bài",
        playNow: "Bắt Đầu",
        sortHand: "Xếp Bài",
        playCards: "Đánh Bài",
        passTurn: "Bỏ Lượt",
        drawCard: "Bốc Nọc",
        eatCard: "Ăn Bài",
        layPhom: "Hạ Phỏm",
        attachPhomHint: "Chọn bài rồi chạm Phỏm để Gửi",
        declareSam: "Báo Sâm",
        revealCards: "Lật Bài",
        tapToPeek: "Chạm từng lá để nặn bài",
        waitingHostRematch: "Chờ chủ bàn chia ván mới...",
        waitingRoomBtn: "Phòng Chờ",
        newMatch: "Ván Mới",
        victory: "Chiến Thắng!",
        defeat: "Chưa May Mắn",
        pointsEarned: "Điểm thay đổi",
        beginnerGuide: "Hướng Dẫn Luật Chơi",
        quickChats: ["Chào cả nhà!", "Đánh hay quá!", "Nhanh tay nào!", "Heo đây rồi!"],
        chatPlaceholder: "Nhắn tin trong bàn...",
        send: "Gửi",
        leaderboardTab: "Bảng Xếp Hạng",
        leaderboardWeekly: "Tuần này",
        leaderboardAllTime: "Tổng điểm",
        friendsAndOpponentsTab: "Bạn Bè & Đối Thủ",
        matchHistoryTab: "Nhật Ký Đấu",
        friendsTitle: "Bạn Bè",
        friendsListTab: "Danh Sách Bạn",
        findFriendsTab: "Tìm Kết Bạn",
        friendRequestsSection: "Lời mời kết bạn",
        confirmedFriendsSection: "Bạn bè đã kết nối",
        recentOpponentsSection: "Đối thủ gần đây",
        otherPlayersSection: "Người chơi khác",
        findFriendHint: "Tìm theo tên hoặc mã ID (vd: BV...)...",
        addFriendBtn: "Kết bạn",
        friendInviteSentBadge: "Đã gửi",
        friendBadge: "Bạn bè",
        unfriendBtn: "Hủy bạn",
        cancelInviteBtn: "Thu hồi",
        emptyFriendsHint: "Bạn chưa có bạn bè nào. Chuyển sang mục Tìm Kết Bạn để gửi lời mời nhé!",
        emptyFindFriendsHint: "Không tìm thấy người chơi phù hợp.",
        friendInviteSentToast: "Đã gửi lời mời kết bạn!",
        friendAcceptedToast: "Đã kết nối bạn bè!",
        friendDeclinedToast: "Đã từ chối lời mời kết bạn.",
        friendRemovedToast: "Đã cập nhật danh sách bạn bè.",
        alreadyFriendsToast: "Hai bạn đã là bạn bè.",
        alreadyPendingToast: "Lời mời kết bạn đang chờ phản hồi.",
        weeklyLeaderboard: "Bảng Vàng Cao Thủ",
        opponentsHistory: "Bạn Bè & Đối Thủ Đã Gặp",
        matchLogsTitle: "Lịch Sử Đấu Bản Thân",
        emptyMatches: "Chưa có nhật ký trận đấu. Hãy chơi một ván để lưu lại kết quả.",
        emptyOpponents: "Chưa có lịch sử đối thủ. Chơi trực tuyến để ghi nhận.",
        dailyMissions: "Nhiệm Vụ Hằng Ngày",
        missionsAndEventsTab: "Hôm Nay & Sự Kiện",
        missionHistoryTab: "Lịch Sử Nhiệm Vụ",
        dailyResetHint: "Làm mới 00:00",
        allDailyMissionsClaimed: "Bạn đã hoàn thành toàn bộ nhiệm vụ hôm nay! Xem lại trong Lịch Sử Nhiệm Vụ.",
        missionHistorySummaryTitle: "Tổng kết nhiệm vụ",
        missionsCompletedLabel: "Nhiệm vụ",
        activeDaysLabel: "Ngày tham gia",
        emptyMissionHistory: "Chưa có lịch sử nhiệm vụ. Hoàn thành nhiệm vụ hôm nay để ghi nhận nhé!",
        unclaimedExpiredLabel: "Chưa nhận thưởng",
        dailyCheckIn: "Điểm Danh Hằng Ngày",
        dailyCheckInDesc: "Nhận ngay +25 điểm xếp hạng mỗi ngày",
        holidayEvents: "Sự Kiện Lễ Hội",
        rankPromotionMissions: "Nhiệm Vụ Thăng Hạng",
        minorRankUpBadge: "Hạng nhỏ",
        majorRankUpBadge: "Hạng lớn",
        rankUpQualifiedBadge: "Đã đạt mốc! Nhận ngay",
        rankUpLockedPrevHint: "Hoàn thành các mốc trước đó",
        claim: "Nhận Quà",
        claimed: "Đã Nhận",
        settings: "Cài Đặt & Tài Khoản",
        profileCustomize: "Tùy Chỉnh Hồ Sơ",
        displayNameLabel: "Tên hiển thị",
        chooseAvatar: "Ảnh đại diện",
        pickPhotoFromDevice: "Chọn ảnh từ máy",
        takePhoto: "Chụp ảnh mới",
        cameraPermissionDenied: "Bạn chưa cấp quyền máy ảnh để chụp ảnh.",
        photoLoadError: "Không đọc được ảnh vừa chọn.",
        avatarUpdatedHint: "Đã cập nhật ảnh mới — nhấn Lưu Hồ Sơ để áp dụng.",
        chooseFrame: "Chọn Khung Viền",
        chooseTitle: "Chọn Danh Hiệu",
        showOnLeaderboard: "Hiển thị trên Bảng Xếp Hạng",
        saveProfile: "Lưu Hồ Sơ",
        languageLabel: "Ngôn ngữ",
        notificationsLabel: "Thông báo nhắc nhở",
        notificationsDesc: "Nhận thông báo sự kiện và kết quả ván bài",
        testNotification: "Thử Thông Báo",
        cloudSyncTitle: "Đồng Bộ Đám Mây",
        syncedAll: "Đã đồng bộ tất cả dữ liệu",
        pendingSyncPrefix: "Chờ đồng bộ:",
        syncNow: "Đồng Bộ Ngay",
        signOut: "Đăng Xuất",
        offlineModeNotice: "Đang chơi ngoại tuyến. Điểm được lưu cục bộ trên máy.",
        close: "Đóng",
        roomCodeLabel: "Mã bàn",
        copyCodeSuccess: "Đã sao chép mã bàn!",
        invalidMoveMsg: "Nước đi không hợp lệ! Hãy kiểm tra lại bộ bài.",
        winsLabel: "Thắng",
        matchesLabel: "Trận",
        chatTab: "Trò Chuyện",
        editProfileDesc: "Chỉnh sửa hồ sơ",
        activeRoomGuardTitle: "Bạn đang trong một bàn khác",
        activeRoomGuardBody: "Bạn đang tham gia bàn %@ (Mã %@). Vui lòng rời bàn hiện tại trước khi tạo hoặc vào bàn mới.",
        stayAndEnterTableBtn: "Vào lại bàn đang chơi",
        leaveTableToChooseBtn: "Rời bàn & Chọn trò chơi khác",
        moveLeft: "Chuyển trái",
        moveRight: "Chuyển phải",
        rankProgressLabel: "Tiến độ thăng hạng",
        rankCriteriaTitle: "Điều kiện thăng hạng tuần tự",
        rankReqPoints: "Điểm xếp hạng",
        rankReqWinRate: "Tỉ lệ thắng",
        rankReqWinStreak: "Chuỗi thắng liên tiếp",
        rankSeqWaitPrevStep: "Hoàn thành bước trước để mở",
        maxRankLabel: "Hạng cao nhất",
        playerDetailTitle: "Chi Tiết Người Chơi",
        rankConditionsMetLabel: "Điều kiện lên rank đã đáp ứng",
        titleLabel: "Danh hiệu",
        winRateChartTitle: "Biểu Đồ Tỉ Lệ Thắng",
        lossesLabel: "Thua",
        personalMatchHistoryTitle: "Lịch Sử Đấu Bản Thân",
        tableColTime: "Thời gian",
        tableColGame: "Trò chơi",
        tableColCoPlayers: "Chơi cùng",
        tableColResult: "Kết quả",
        tableColPoints: "Điểm",
        incompleteMissionsSectionTitle: "Nhiệm vụ chưa hoàn thành & mới",
        newMissionsSectionTitle: "Nhiệm vụ mới / Đang mở",
        currentRankUpMissionTitle: "Nhiệm vụ lên rank hiện tại",
        noIncompleteMissionsHint: "Bạn đã hoàn thành toàn bộ nhiệm vụ hằng ngày hôm nay!",
        noNewMissionsHint: "Chưa có nhiệm vụ mới.",
        viewMoreHistory: "Xem thêm",
        coPlayerAccountTitle: "Tài khoản người chơi",
        playerIdLabel: "Mã ID",
        copyIdSuccess: "Đã sao chép mã ID",
        sendFriendRequestBtn: "Gửi lời mời kết bạn",
        botOpponentNoProfileNote: "Đây là đối thủ Máy (AI).",
        adminPasswordTitle: "Bảng Quản Trị",
        adminPasswordDesc: "Nhập mật mã quản trị để chỉnh sửa nhiệm vụ & điều kiện lên hạng.",
        adminPasswordHint: "Mật mã quản trị",
        adminUnlock: "Mở Khóa",
        adminWrongPassword: "Mật mã không đúng. Vui lòng thử lại!",
        adminPanelTitle: "Cấu Hình Toàn Cục",
        adminMissionsTab: "Nhiệm Vụ Mới",
        adminRankTab: "Điều Kiện Hạng",
        adminMissionTitleViHint: "Tên nhiệm vụ (Tiếng Việt)",
        adminMissionTitleEnHint: "Tên nhiệm vụ (English)",
        adminMissionMetricLabel: "Loại điều kiện",
        adminMetricGames: "Số ván chơi",
        adminMetricWins: "Số ván thắng",
        adminMetricChats: "Tin nhắn trò chuyện",
        adminMissionTargetHint: "Mục tiêu (số lượng)",
        adminMissionRewardHint: "Điểm thưởng",
        adminDifficultyLabel: "Độ khó nhiệm vụ",
        adminAddMissionBtn: "Thêm Nhiệm Vụ Chung",
        adminCustomMissionsHeader: "Nhiệm vụ đã thêm",
        adminNoCustomMissions: "Chưa có nhiệm vụ tùy chỉnh nào.",
        adminMinWinRateHint: "Tỉ lệ thắng tối thiểu chuẩn (%)",
        adminMinWinStreakHint: "Chuỗi thắng liên tiếp tối thiểu chuẩn",
        adminRankThresholdsHeader: "Điểm tối thiểu từng bậc hạng",
        adminSaveRankBtn: "Lưu Điều Kiện Hạng",
        adminResetDefaultsBtn: "Khôi phục mặc định",
        adminMissionAddedMsg: "Đã thêm nhiệm vụ mới cho tất cả người chơi!",
        adminRankSavedMsg: "Đã cập nhật điều kiện thăng hạng mới!"
    )

    public static let en = AppStrings(
        isVietnamese: false,
        appName: "Bai Viet",
        tagline: "Vietnamese Card Classics • Play with Friends & AI",
        signInWithGoogle: "Sign in with Google",
        googleSignInMissingConfig: "GoogleService-Info.plist is not bundled yet. You can play Offline vs AI right away!",
        offlineVsBot: "Play Offline vs AI",
        authDisclaimer: "Points are for friendly ranking only — zero real-money wagering.",
        navPlay: "Lobby",
        navFriends: "Friends",
        navSocial: "Rankings",
        navRewards: "Quests",
        navProfile: "Settings",
        welcomeBack: "Welcome back",
        rankLabel: "Rank",
        selectGame: "Select Game",
        playVsBot: "Play vs AI",
        createOnlineRoom: "Create Friend Table",
        joinRoomByCode: "Join by Room Code",
        roomCodeHint: "Enter room code (e.g. BV4821)",
        join: "Join",
        activeRooms: "Open Game Tables",
        emptyRooms: "No waiting rooms yet. Create one now!",
        roomStatusWaiting: "Waiting",
        roomStatusPlaying: "Playing",
        roomStatusFinished: "Finished",
        swipeDeleteHint: "Swipe left to delete room",
        swipeDeleteBotHint: "Swipe AI left to remove from table",
        removeBotLabel: "Remove AI",
        deleteRoom: "Delete",
        roomCreatorBadge: "Yours",
        betPointsLabel: "Stake",
        betPointsHint: "Win stake points (0–1000)",
        notificationsTitle: "Notifications",
        notificationsBadgeDesc: "View invitations and game news",
        notifFilterAll: "All",
        notifFilterRoomInvites: "Table Invites",
        notifFilterFriendInvites: "Friends",
        notifFilterGameNews: "News",
        notifEmptyAll: "No notifications right now.",
        confirmBtn: "Confirm",
        declineBtn: "Decline",
        notifRoomInviteDesc: "invited you to table",
        notifRoomDeletedBadge: "Table deleted",
        notifRoomDeletedMessage: "Table has been deleted.",
        notifInviteDeclinedToast: "Room invitation declined.",
        notifFriendInviteDesc: "wants to add you as a friend",
        gameNewsRankHeader: "New Rank Rules",
        gameNewsMissionHeader: "New System Mission",
        gameNewsEventHeader: "Active Event",
        inviteFriendsBtn: "Invite",
        inviteDialogTitle: "Invite Players to Table",
        inviteSearchHint: "Search by name or ID (e.g. BV...)...",
        inviteFriendsSection: "Friends",
        invitePublicSection: "Other Players",
        inviteActionBtn: "Invite",
        invitedPendingBadge: "Invited",
        invitedSuccessPrefix: "Sent room invite to",
        inviteEmptySearch: "No matching players found.",
        roomInviteNoteHint: "If friends haven't joined yet, you can still press Start and add AI bots.",
        difficultyLabel: "AI Difficulty",
        publicRoom: "Public",
        privateRoom: "Private (code only)",
        maxPlayers: "Max Players",
        createRoom: "Create Table",
        createTableTitle: "Create Table",
        playWithBotOption: "Play vs AI",
        playWithBotDesc: "Practice offline against AI bots",
        playWithFriendsOption: "Play with Friends",
        playWithFriendsDesc: "Host an online table with invite code & stakes",
        startFriendTable: "Open Friend Table",
        cancel: "Cancel",
        waitingPlayers: "Seated Players",
        addBot: "Add AI Bot",
        startMatch: "Start Match",
        leaveRoom: "Leave Table",
        backToLobby: "Back to Lobby",
        dealCards: "Deal Cards",
        playNow: "Start",
        sortHand: "Sort",
        playCards: "Play",
        passTurn: "Pass",
        drawCard: "Draw Deck",
        eatCard: "Claim",
        layPhom: "Lay Melds",
        attachPhomHint: "Select card then tap a meld to attach",
        declareSam: "Declare Sam",
        revealCards: "Reveal Cards",
        tapToPeek: "Tap each card to peek",
        waitingHostRematch: "Waiting for host to start next match...",
        waitingRoomBtn: "Lobby Room",
        newMatch: "Play Again",
        victory: "Victory!",
        defeat: "Better Luck Next Hand",
        pointsEarned: "Points delta",
        beginnerGuide: "Rules & Guide",
        quickChats: ["Hello everyone!", "Nice move!", "Your turn!", "Beware of the 2!"],
        chatPlaceholder: "Type a table message...",
        send: "Send",
        leaderboardTab: "Leaderboard",
        leaderboardWeekly: "Weekly",
        leaderboardAllTime: "All-Time",
        friendsAndOpponentsTab: "Friends & Opponents",
        matchHistoryTab: "Match Log",
        friendsTitle: "Friends",
        friendsListTab: "My Friends",
        findFriendsTab: "Find Friends",
        friendRequestsSection: "Friend Requests",
        confirmedFriendsSection: "Connected Friends",
        recentOpponentsSection: "Recent Opponents",
        otherPlayersSection: "Other Players",
        findFriendHint: "Search by name or ID (e.g. BV...)...",
        addFriendBtn: "Add Friend",
        friendInviteSentBadge: "Sent",
        friendBadge: "Friend",
        unfriendBtn: "Remove",
        cancelInviteBtn: "Cancel",
        emptyFriendsHint: "No friends yet. Switch to Find Friends to send requests!",
        emptyFindFriendsHint: "No matching players found.",
        friendInviteSentToast: "Friend request sent!",
        friendAcceptedToast: "Friend added!",
        friendDeclinedToast: "Friend request declined.",
        friendRemovedToast: "Friend list updated.",
        alreadyFriendsToast: "You are already friends.",
        alreadyPendingToast: "Friend request already pending.",
        weeklyLeaderboard: "Hall of Champions",
        opponentsHistory: "Friends & Opponents",
        matchLogsTitle: "Personal Match History",
        emptyMatches: "No match history yet. Play a round to save results.",
        emptyOpponents: "No opponent history yet. Play online to record rivals.",
        dailyMissions: "Daily Missions",
        missionsAndEventsTab: "Today & Events",
        missionHistoryTab: "Mission History",
        dailyResetHint: "Resets 00:00",
        allDailyMissionsClaimed: "All daily missions claimed! View them anytime in Mission History.",
        missionHistorySummaryTitle: "Mission Summary",
        missionsCompletedLabel: "Missions",
        activeDaysLabel: "Active Days",
        emptyMissionHistory: "No mission history yet. Complete today's missions to record progress!",
        unclaimedExpiredLabel: "Unclaimed",
        dailyCheckIn: "Daily Check-In",
        dailyCheckInDesc: "Claim +25 free ranking points every day",
        holidayEvents: "Seasonal Events",
        rankPromotionMissions: "Rank Promotion Quests",
        minorRankUpBadge: "Minor Rank",
        majorRankUpBadge: "Major Rank",
        rankUpQualifiedBadge: "Qualified! Claim now",
        rankUpLockedPrevHint: "Clear earlier milestones first",
        claim: "Claim",
        claimed: "Claimed",
        settings: "Settings & Account",
        profileCustomize: "Customize Profile",
        displayNameLabel: "Display Name",
        chooseAvatar: "Profile Photo",
        pickPhotoFromDevice: "Choose from Library",
        takePhoto: "Take Photo",
        cameraPermissionDenied: "Camera permission was denied.",
        photoLoadError: "Unable to load selected image.",
        avatarUpdatedHint: "New photo selected — tap Save Profile to apply.",
        chooseFrame: "Choose Frame",
        chooseTitle: "Choose Title",
        showOnLeaderboard: "Show on Public Leaderboard",
        saveProfile: "Save Profile",
        languageLabel: "Language",
        notificationsLabel: "Push Alerts",
        notificationsDesc: "Notify on event bonuses & match completions",
        testNotification: "Send Test Alert",
        cloudSyncTitle: "Cloud Sync",
        syncedAll: "All records synced",
        pendingSyncPrefix: "Pending sync:",
        syncNow: "Sync Now",
        signOut: "Sign Out",
        offlineModeNotice: "Offline mode active. Stats stored locally on device.",
        close: "Close",
        roomCodeLabel: "Code",
        copyCodeSuccess: "Room code copied!",
        invalidMoveMsg: "Invalid card combination. Check the rules or combo type!",
        winsLabel: "Wins",
        matchesLabel: "Matches",
        chatTab: "Table Chat",
        editProfileDesc: "Edit profile",
        activeRoomGuardTitle: "Already in another table",
        activeRoomGuardBody: "You are currently in %@ (Code %@). Leave your current table before joining or creating another.",
        stayAndEnterTableBtn: "Return to current table",
        leaveTableToChooseBtn: "Leave & Choose another game",
        moveLeft: "Move left",
        moveRight: "Move right",
        rankProgressLabel: "Rank Progress",
        rankCriteriaTitle: "Sequential Rank Requirements",
        rankReqPoints: "Points",
        rankReqWinRate: "Win Rate",
        rankReqWinStreak: "Win Streak",
        rankSeqWaitPrevStep: "Clear previous step first",
        maxRankLabel: "Max Rank Reached",
        playerDetailTitle: "Player Details",
        rankConditionsMetLabel: "Rank-up criteria met",
        titleLabel: "Title",
        winRateChartTitle: "Win Rate Chart",
        lossesLabel: "Losses",
        personalMatchHistoryTitle: "Personal Match History",
        tableColTime: "Time",
        tableColGame: "Game",
        tableColCoPlayers: "Co-Players",
        tableColResult: "Result",
        tableColPoints: "Points",
        incompleteMissionsSectionTitle: "Incomplete & New Missions",
        newMissionsSectionTitle: "New / Open Missions",
        currentRankUpMissionTitle: "Current Rank-Up Mission",
        noIncompleteMissionsHint: "All daily missions for today are complete!",
        noNewMissionsHint: "No new missions right now.",
        viewMoreHistory: "View more",
        coPlayerAccountTitle: "Player Account",
        playerIdLabel: "Player ID",
        copyIdSuccess: "Player ID copied",
        sendFriendRequestBtn: "Send Friend Request",
        botOpponentNoProfileNote: "AI bot opponent.",
        adminPasswordTitle: "Admin Panel",
        adminPasswordDesc: "Enter admin passcode to manage global missions and rank conditions.",
        adminPasswordHint: "Admin Passcode",
        adminUnlock: "Unlock",
        adminWrongPassword: "Incorrect passcode. Please try again!",
        adminPanelTitle: "Global Config",
        adminMissionsTab: "New Missions",
        adminRankTab: "Rank Rules",
        adminMissionTitleViHint: "Mission Title (Vietnamese)",
        adminMissionTitleEnHint: "Mission Title (English)",
        adminMissionMetricLabel: "Tracking Metric",
        adminMetricGames: "Games Played",
        adminMetricWins: "Games Won",
        adminMetricChats: "Chat Messages",
        adminMissionTargetHint: "Target Count",
        adminMissionRewardHint: "Reward Points",
        adminDifficultyLabel: "Mission Difficulty",
        adminAddMissionBtn: "Add Global Mission",
        adminCustomMissionsHeader: "Added Missions",
        adminNoCustomMissions: "No custom missions yet.",
        adminMinWinRateHint: "Base Minimum Win Rate (%)",
        adminMinWinStreakHint: "Base Minimum Win Streak",
        adminRankThresholdsHeader: "Min Points per Rank Tier",
        adminSaveRankBtn: "Save Rank Rules",
        adminResetDefaultsBtn: "Reset Defaults",
        adminMissionAddedMsg: "Added new mission for all players!",
        adminRankSavedMsg: "Updated global rank promotion rules!"
    )

    public static func forLanguage(_ code: String) -> AppStrings {
        code == "en" ? .en : .vi
    }
}
