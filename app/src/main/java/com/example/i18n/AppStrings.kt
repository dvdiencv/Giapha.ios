package com.example.i18n

import androidx.compose.runtime.staticCompositionLocalOf

interface AppStrings {
    val isVietnamese: Boolean
    val appName: String
    val tagline: String
    val signInWithGoogle: String
    val playOfflineGuest: String
    val authSecurityNote: String
    val noVirtualCurrencyNote: String
    val navPlay: String
    val navFriends: String
    val navSocial: String
    val navRewards: String
    val navProfile: String
    val offlineVsBot: String
    val onlineRooms: String
    val difficultyLabel: String
    val beginnerGuide: String
    val playNow: String
    val chooseGameTitle: String
    val enterTableCodeBtn: String
    val openRoomsScreenBtn: String
    val enterCodeAndPlay: String
    val activeTablesTitle: String
    val createTableTitle: String
    val playWithBotOption: String
    val playWithBotDesc: String
    val playWithFriendsOption: String
    val playWithFriendsDesc: String
    val startFriendTable: String
    val createRoom: String
    val joinByCode: String
    val enterRoomCode: String
    val roomNameHint: String
    val publicRoom: String
    val privateRoom: String
    val maxPlayers: String
    val betPointsHint: String
    val betPointsLabel: String
    val create: String
    val join: String
    val cancel: String
    val close: String
    val waitingPlayers: String
    val addBot: String
    val removeBotLabel: String
    val swipeDeleteBotHint: String
    val inviteFriendsBtn: String
    val inviteDialogTitle: String
    val inviteSearchHint: String
    val inviteFriendsSection: String
    val invitePublicSection: String
    val inviteEmptySearch: String
    val inviteActionBtn: String
    val invitedSuccessPrefix: String
    val startMatch: String
    val leaveRoom: String
    val waitingRoomBtn: String
    val activeRoomGuardTitle: String
    val activeRoomGuardBody: String
    val leaveTableToChooseBtn: String
    val stayAndEnterTableBtn: String
    val activeTableBannerLabel: String
    val reenterTableBtn: String
    val waitingHostRematch: String
    val roomStatusWaiting: String
    val roomStatusPlaying: String
    val roomStatusFinished: String
    val deleteRoom: String
    val swipeDeleteRoomHint: String
    val roomCreatorBadge: String
    val roomCodeLabel: String
    val copyCodeSuccess: String
    val dealCards: String
    val dealingCards: String
    val moveLeft: String
    val moveRight: String
    val layPhom: String
    val attachPhomHint: String
    val declareSam: String
    val baCayDealer: String
    val tapToPeek: String
    val playCards: String
    val passTurn: String
    val sortHand: String
    val drawCard: String
    val eatCard: String
    val revealCards: String
    val newMatch: String
    val backToLobby: String
    val yourTurn: String
    val waitingTurn: String
    val victory: String
    val defeat: String
    val pointsEarned: String
    val chatPlaceholder: String
    val send: String
    val chatTab: String
    val quickChats: List<String>
    val leaderboardTab: String
    val weeklyRank: String
    val allTimeRank: String
    val friendsOpponentsTab: String
    val matchLogTab: String
    val addFriend: String
    val friendBadge: String
    val matchesLabel: String
    val winsLabel: String
    val dailyCheckIn: String
    val dailyCheckInDesc: String
    val claimed: String
    val claim: String
    val dailyMissions: String
    val missionsAndEventsTab: String
    val missionHistoryTab: String
    val dailyResetHint: String
    val missionHistorySummaryTitle: String
    val missionsCompletedLabel: String
    val activeDaysLabel: String
    val emptyMissionHistory: String
    val allDailyMissionsClaimed: String
    val unclaimedExpiredLabel: String
    val holidayEvents: String
    val rankPromotionMissions: String
    val minorRankUpBadge: String
    val majorRankUpBadge: String
    val minorRankUpTitle: String
    val minorRankUpDesc: String
    val majorRankUpTitle: String
    val majorRankUpDesc: String
    val rankUpReadyToClaimPrefix: String
    val rankUpClaimedCountPrefix: String
    val rankUpTimesSuffix: String
    val rankUpNextTargetPrefix: String
    val rankUpQualifiedBadge: String
    val rankUpLockedPrevHint: String
    val rankSeqWaitPrevStep: String
    val profileCustomize: String
    val editProfileDesc: String
    val maxRankLabel: String
    val rankCriteriaTitle: String
    val rankReqPoints: String
    val rankReqWinRate: String
    val rankReqStreak: String
    val displayNameLabel: String
    val saveProfile: String
    val chooseAvatar: String
    val pickPhotoFromDevice: String
    val takePhoto: String
    val cameraPermissionDenied: String
    val avatarUpdatedHint: String
    val photoLoadError: String
    val chooseFrame: String
    val chooseTitle: String
    val achievements: String
    val settings: String
    val languageLabel: String
    val notificationsLabel: String
    val notificationsDesc: String
    val testNotification: String
    val cloudSyncTitle: String
    val syncNow: String
    val pendingSyncPrefix: String
    val syncedAll: String
    val showOnLeaderboard: String
    val signOut: String
    val emptyRooms: String
    val emptyMatchLogs: String
    val emptyOpponents: String
    val invalidMoveMsg: String
    val loadingText: String
    val retry: String
    val adminPasswordTitle: String
    val adminPasswordDesc: String
    val adminPasswordHint: String
    val adminUnlock: String
    val adminWrongPassword: String
    val adminPanelTitle: String
    val adminMissionsTab: String
    val adminRankTab: String
    val adminMissionTitleViHint: String
    val adminMissionTitleEnHint: String
    val adminMissionMetricLabel: String
    val adminMetricGames: String
    val adminMetricWins: String
    val adminMetricChats: String
    val adminMissionTargetHint: String
    val adminMissionRewardHint: String
    val adminDifficultyLabel: String
    val adminAddMissionBtn: String
    val adminCustomMissionsHeader: String
    val adminNoCustomMissions: String
    val adminMissionAddedMsg: String
    val adminRankSavedMsg: String
    val adminMinWinRateHint: String
    val adminMinWinStreakHint: String
    val adminRankThresholdsHeader: String
    val adminResetDefaultsBtn: String
    val adminSaveRankBtn: String
    val friendsScreenTitle: String
    val confirmedFriendsTab: String
    val findFriendsTab: String
    val searchPlayersHint: String
    val sendFriendInviteBtn: String
    val friendInviteSentBadge: String
    val friendInviteSentToast: String
    val alreadyFriendsToast: String
    val alreadyPendingToast: String
    val friendAcceptedToast: String
    val friendDeclinedToast: String
    val friendRemovedToast: String
    val removeFriendBtn: String
    val cancelInviteBtn: String
    val confirmBtn: String
    val declineBtn: String
    val emptyConfirmedFriends: String
    val emptyFindFriends: String
    val notificationsTitle: String
    val notifFilterAll: String
    val notifFilterRoomInvites: String
    val notifFilterFriendInvites: String
    val notifFilterGameNews: String
    val notifRoomInviteDesc: String
    val notifFriendInviteDesc: String
    val notifEmptyAll: String
    val notifInviteDeclinedToast: String
    val notifRoomDeletedBadge: String
    val invitedPendingBadge: String
    val roomInviteNoteHint: String
    val gameNewsSystemLabel: String
    val gameNewsMissionHeader: String
    val gameNewsEventHeader: String
    val gameNewsRankHeader: String
    val playerDetailTitle: String
    val playerDetailTapHint: String
    val rankCriteriaProgressLabel: String
    val winRateChartTitle: String
    val totalMatchesStat: String
    val winsStat: String
    val lossesStat: String
    val winStreakStat: String
    val noChartDataHint: String
    val winRateByGameTitle: String
    val matchHistoryTableTitle: String
    val tableColGame: String
    val tableColResult: String
    val tableColPoints: String
    val tableColTime: String
    val resultWinBadge: String
    val resultLossBadge: String
    val incompleteDailyMissionsTitle: String
    val currentRankMissionTitle: String
    val playerIdLabel: String
    val copyIdSuccess: String
    val coPlayerAccountTitle: String
    val sendFriendRequestBtn: String
    val botOpponentNoProfileNote: String
}

object AppStringsVi : AppStrings {
    override val isVietnamese = true
    override val appName = "Bài Việt"
    override val tagline = "Sới bài truyền thống hiện đại • Tích điểm xếp hạng, không tiền ảo"
    override val signInWithGoogle = "Đăng nhập bằng Google"
    override val playOfflineGuest = "Chơi Ngoại Tuyến (Đấu với Máy)"
    override val authSecurityNote = "Tài khoản được bảo vệ an toàn bởi Google Sign-In & Cloud Firestore."
    override val noVirtualCurrencyNote = "100% giải trí lành mạnh — chỉ tích điểm xếp hạng sau mỗi ván thắng, không sử dụng tiền ảo."
    override val navPlay = "Sới Bài"
    override val navFriends = "Bạn Bè"
    override val navSocial = "Xếp Hạng"
    override val navRewards = "Nhiệm Vụ"
    override val navProfile = "Cài Đặt"
    override val offlineVsBot = "Chơi Ngoại Tuyến với Máy"
    override val onlineRooms = "Bàn Chơi Trực Tuyến"
    override val difficultyLabel = "Độ khó máy"
    override val beginnerGuide = "Hướng dẫn cơ bản"
    override val playNow = "Vào Bàn Ngay"
    override val chooseGameTitle = "Chọn Trò Chơi"
    override val enterTableCodeBtn = "Nhập mã bàn"
    override val openRoomsScreenBtn = "Nhập Mã Bàn & Danh Sách Bàn"
    override val enterCodeAndPlay = "Vào Chơi"
    override val activeTablesTitle = "Các Bàn Đang Có"
    override val createTableTitle = "Tạo Bàn Chơi"
    override val playWithBotOption = "Chơi với Máy"
    override val playWithBotDesc = "Đấu ngay cùng máy"
    override val playWithFriendsOption = "Chơi với Bạn"
    override val playWithFriendsDesc = "Tạo bàn trực tuyến mời bạn bè"
    override val startFriendTable = "Tạo Bàn Chơi Với Bạn"
    override val createRoom = "Tạo Bàn"
    override val joinByCode = "Vào bằng Mã"
    override val enterRoomCode = "Nhập mã bàn (VD: BV4829)"
    override val roomNameHint = "Tên bàn chơi"
    override val publicRoom = "Công khai"
    override val privateRoom = "Riêng tư (Mã)"
    override val maxPlayers = "Số người chơi"
    override val betPointsHint = "Số điểm cược (0 - 1000)"
    override val betPointsLabel = "Cược"
    override val create = "Tạo bàn"
    override val join = "Tham gia"
    override val cancel = "Hủy"
    override val close = "Đóng"
    override val waitingPlayers = "Bàn chờ trực tuyến"
    override val addBot = "Thêm Máy"
    override val removeBotLabel = "Xóa"
    override val swipeDeleteBotHint = "Kéo sang trái ô Máy để xóa"
    override val inviteFriendsBtn = "+ Mời bạn"
    override val inviteDialogTitle = "Mời Bạn Vào Chơi"
    override val inviteSearchHint = "Tìm theo tên người chơi..."
    override val inviteFriendsSection = "Danh sách bạn bè"
    override val invitePublicSection = "Danh sách chung"
    override val inviteEmptySearch = "Không tìm thấy người chơi phù hợp."
    override val inviteActionBtn = "Mời"
    override val invitedSuccessPrefix = "Đã gửi lời mời vào bàn cho:"
    override val startMatch = "Bắt Đầu Ván"
    override val leaveRoom = "Thoát Bàn"
    override val waitingRoomBtn = "Bàn Chờ"
    override val activeRoomGuardTitle = "Đang Ở Trong Bàn"
    override val activeRoomGuardBody = "Bạn đang ở trong bàn %1\$s (Mã bàn: %2\$s). Vui lòng thoát bàn trước khi chọn trò chơi mới."
    override val leaveTableToChooseBtn = "Thoát bàn"
    override val stayAndEnterTableBtn = "Không thoát bàn"
    override val activeTableBannerLabel = "Đang ở trong bàn"
    override val reenterTableBtn = "Vào lại"
    override val waitingHostRematch = "Đang chờ chủ bàn chia ván mới..."
    override val roomStatusWaiting = "Đang chờ"
    override val roomStatusPlaying = "Đang chơi"
    override val roomStatusFinished = "Vừa xong ván"
    override val deleteRoom = "Xóa bàn"
    override val swipeDeleteRoomHint = "Trượt sang trái bàn bạn tạo để xóa"
    override val roomCreatorBadge = "Bạn tạo"
    override val roomCodeLabel = "Mã bàn"
    override val copyCodeSuccess = "Đã sao chép mã bàn"
    override val dealCards = "Chia Bài"
    override val dealingCards = "Đang chia bài..."
    override val moveLeft = "Sang trái"
    override val moveRight = "Sang phải"
    override val layPhom = "Hạ Phỏm"
    override val attachPhomHint = "Chạm bộ phỏm sáng để gửi/úp bài"
    override val declareSam = "Báo Sâm"
    override val baCayDealer = "Chương"
    override val tapToPeek = "Chạm bài để nặn"
    override val playCards = "Đánh Bài"
    override val passTurn = "Bỏ Lượt"
    override val sortHand = "Xếp bài"
    override val drawCard = "Bốc Nọc"
    override val eatCard = "Ăn Bài"
    override val revealCards = "Lật Bài"
    override val newMatch = "Chia Ván Mới"
    override val backToLobby = "Về Sảnh"
    override val yourTurn = "Lượt của bạn"
    override val waitingTurn = "Đang chờ"
    override val victory = "Chiến Thắng!"
    override val defeat = "Hoàn Thành Ván"
    override val pointsEarned = "Điểm thưởng"
    override val chatPlaceholder = "Nhắn tin trong bàn..."
    override val send = "Gửi"
    override val chatTab = "Trò chuyện"
    override val quickChats = listOf("Chào cả nhà!", "Nhanh tay nhé!", "Đánh hay quá!", "Chúc may mắn!")
    override val leaderboardTab = "Bảng Xếp Hạng"
    override val weeklyRank = "Hạng Tuần"
    override val allTimeRank = "Tổng Điểm"
    override val friendsOpponentsTab = "Bạn Bè & Đối Thủ"
    override val matchLogTab = "Nhật Ký Đấu"
    override val addFriend = "Kết bạn"
    override val friendBadge = "Bạn bè"
    override val matchesLabel = "trận"
    override val winsLabel = "thắng"
    override val dailyCheckIn = "Điểm Danh Hằng Ngày"
    override val dailyCheckInDesc = "Mở ứng dụng và nhấn Nhận quà mỗi ngày để nhận +25 điểm xếp hạng."
    override val claimed = "Đã nhận"
    override val claim = "Nhận quà"
    override val dailyMissions = "Nhiệm Vụ Hằng Ngày"
    override val missionsAndEventsTab = "Hôm Nay & Sự Kiện"
    override val missionHistoryTab = "Lịch Sử Nhiệm Vụ"
    override val dailyResetHint = "Làm mới 1 lần/ngày"
    override val missionHistorySummaryTitle = "Tổng Kết Nhiệm Vụ"
    override val missionsCompletedLabel = "nhiệm vụ"
    override val activeDaysLabel = "ngày"
    override val emptyMissionHistory = "Chưa có lịch sử làm nhiệm vụ. Hãy hoàn thành nhiệm vụ hằng ngày để lưu lại thành tích!"
    override val allDailyMissionsClaimed = "Bạn đã hoàn thành và nhận tất cả nhiệm vụ hôm nay. Xem lại bên Lịch Sử Nhiệm Vụ!"
    override val unclaimedExpiredLabel = "Chưa nhận quà"
    override val holidayEvents = "Sự Kiện & Ngày Lễ"
    override val rankPromotionMissions = "Nhiệm Vụ Thăng Hạng"
    override val minorRankUpBadge = "Hạng nhỏ"
    override val majorRankUpBadge = "Hạng lớn"
    override val minorRankUpTitle = "Thăng 1 Hạng Nhỏ"
    override val minorRankUpDesc = "Thăng 1 bậc trong cùng hạng (VD: Đồng III lên Đồng II) để nhận +50 điểm."
    override val majorRankUpTitle = "Thăng 1 Hạng Lớn"
    override val majorRankUpDesc = "Thăng lên bậc hạng lớn tiếp theo (VD: Đồng lên Bạc) để nhận +100 điểm."
    override val rankUpReadyToClaimPrefix = "Có thể nhận:"
    override val rankUpClaimedCountPrefix = "Đã nhận:"
    override val rankUpTimesSuffix = "lần"
    override val rankUpNextTargetPrefix = "Mốc tiếp theo:"
    override val rankUpQualifiedBadge = "Đã đạt điều kiện"
    override val rankUpLockedPrevHint = "Đạt bậc trước để mở khóa"
    override val rankSeqWaitPrevStep = "Hoàn thành bước trước để mở"
    override val profileCustomize = "Tùy Chỉnh Hồ Sơ"
    override val editProfileDesc = "Chỉnh sửa hồ sơ"
    override val maxRankLabel = "Tối đa"
    override val rankCriteriaTitle = "Điều Kiện Lên Rank"
    override val rankReqPoints = "Điểm tích lũy"
    override val rankReqWinRate = "Tỉ lệ thắng ≥ 50%"
    override val rankReqStreak = "Thắng liên tiếp ≥ 5 trận"
    override val displayNameLabel = "Tên hiển thị"
    override val saveProfile = "Lưu Hồ Sơ"
    override val chooseAvatar = "Ảnh Đại Diện"
    override val pickPhotoFromDevice = "Chọn ảnh từ thiết bị"
    override val takePhoto = "Chụp ảnh"
    override val cameraPermissionDenied = "Cần cấp quyền Máy ảnh để chụp ảnh đại diện."
    override val avatarUpdatedHint = "Đã chọn ảnh mới — nhấn Lưu Hồ Sơ để áp dụng."
    override val photoLoadError = "Không thể đọc ảnh đã chọn. Vui lòng thử lại."
    override val chooseFrame = "Chọn Khung Viền"
    override val chooseTitle = "Chọn Danh Hiệu"
    override val achievements = "Thành Tựu Độc Đáo"
    override val settings = "Cài Đặt & Đồng Bộ"
    override val languageLabel = "Ngôn ngữ"
    override val notificationsLabel = "Thông báo đẩy & Nhắc nhở"
    override val notificationsDesc = "Nhận thông báo nhiệm vụ ngày, lễ hội, lời mời kết bạn và lời mời vào bàn chơi."
    override val testNotification = "Thử thông báo"
    override val cloudSyncTitle = "Đồng Bộ Đám Mây Đa Thiết Bị"
    override val syncNow = "Đồng bộ ngay"
    override val pendingSyncPrefix = "Đang chờ đồng bộ ván ngoại tuyến:"
    override val syncedAll = "Dữ liệu đã đồng bộ an toàn lên đám mây"
    override val showOnLeaderboard = "Hiển thị trên Bảng xếp hạng"
    override val signOut = "Đăng xuất"
    override val emptyRooms = "Chưa có bàn công khai nào. Hãy tạo bàn mới và mời bạn bè!"
    override val emptyMatchLogs = "Chưa có nhật ký trận đấu. Hãy chơi một ván để lưu lại kết quả."
    override val emptyOpponents = "Chưa có lịch sử đối thủ. Chơi trực tuyến để ghi nhận."
    override val invalidMoveMsg = "Bộ bài chọn chưa hợp lệ hoặc chưa đủ lớn để chặn!"
    override val loadingText = "Đang tải dữ liệu..."
    override val retry = "Thử lại"
    override val adminPasswordTitle = "Xác Thực Quản Trị"
    override val adminPasswordDesc = "Nhập mật khẩu quản trị để mở bảng tạo nhiệm vụ và điều kiện lên rank."
    override val adminPasswordHint = "Nhập mật khẩu quản trị"
    override val adminUnlock = "Mở khóa"
    override val adminWrongPassword = "Mật khẩu không đúng."
    override val adminPanelTitle = "Quản Trị Trò Chơi"
    override val adminMissionsTab = "Thêm Nhiệm Vụ"
    override val adminRankTab = "Điều Kiện Rank"
    override val adminMissionTitleViHint = "Tên nhiệm vụ (Tiếng Việt)"
    override val adminMissionTitleEnHint = "Tên nhiệm vụ (Tiếng Anh - tùy chọn)"
    override val adminMissionMetricLabel = "Loại tiến độ"
    override val adminMetricGames = "Số ván chơi"
    override val adminMetricWins = "Số ván thắng"
    override val adminMetricChats = "Tin nhắn bàn"
    override val adminMissionTargetHint = "Mục tiêu (số lần)"
    override val adminMissionRewardHint = "Điểm thưởng"
    override val adminDifficultyLabel = "Độ khó"
    override val adminAddMissionBtn = "Tạo Nhiệm Vụ Cho Cả Trò Chơi"
    override val adminCustomMissionsHeader = "Nhiệm Vụ Đã Tạo Thêm"
    override val adminNoCustomMissions = "Chưa có nhiệm vụ tạo thêm nào."
    override val adminMissionAddedMsg = "Đã thêm nhiệm vụ mới cho toàn bộ trò chơi!"
    override val adminRankSavedMsg = "Đã cập nhật điều kiện lên rank cho toàn bộ trò chơi!"
    override val adminMinWinRateHint = "Tỉ lệ thắng tối thiểu (%)"
    override val adminMinWinStreakHint = "Số trận thắng liên tiếp tối thiểu"
    override val adminRankThresholdsHeader = "Mốc điểm từng bậc Rank"
    override val adminResetDefaultsBtn = "Mặc định"
    override val adminSaveRankBtn = "Lưu Điều Kiện Rank"
    override val friendsScreenTitle = "Bạn Bè"
    override val confirmedFriendsTab = "Bạn Đã Kết Bạn"
    override val findFriendsTab = "Tìm & Kết Bạn"
    override val searchPlayersHint = "Tìm theo tên hoặc mã ID người chơi..."
    override val sendFriendInviteBtn = "Gửi lời mời"
    override val friendInviteSentBadge = "Đã gửi lời mời"
    override val friendInviteSentToast = "Đã gửi lời mời kết bạn! Chờ người chơi xác nhận."
    override val alreadyFriendsToast = "Hai bạn đã là bạn bè."
    override val alreadyPendingToast = "Đang có lời mời kết bạn chờ xác nhận."
    override val friendAcceptedToast = "Đã xác nhận kết bạn thành công!"
    override val friendDeclinedToast = "Đã từ chối lời mời kết bạn."
    override val friendRemovedToast = "Đã hủy kết bạn / lời mời."
    override val removeFriendBtn = "Hủy kết bạn"
    override val cancelInviteBtn = "Thu hồi"
    override val confirmBtn = "Xác nhận"
    override val declineBtn = "Từ chối"
    override val emptyConfirmedFriends = "Chưa có bạn bè nào được xác nhận. Hãy sang mục Tìm & Kết Bạn để gửi lời mời!"
    override val emptyFindFriends = "Không tìm thấy người chơi phù hợp."
    override val notificationsTitle = "Thông Báo & Lời Mời"
    override val notifFilterAll = "Tất cả"
    override val notifFilterRoomInvites = "Vào bàn"
    override val notifFilterFriendInvites = "Kết bạn"
    override val notifFilterGameNews = "Tin game"
    override val notifRoomInviteDesc = "mời bạn vào bàn chơi"
    override val notifFriendInviteDesc = "đã gửi lời mời kết bạn cho bạn"
    override val notifEmptyAll = "Hiện chưa có thông báo hoặc lời mời mới nào."
    override val notifInviteDeclinedToast = "Đã từ chối lời mời vào bàn."
    override val notifRoomDeletedBadge = "Bàn đã bị xóa"
    override val invitedPendingBadge = "Đã mời"
    override val roomInviteNoteHint = "Lời mời sẽ được gửi tới hộp thư thông báo. Người nhận cần xác nhận để vào bàn."
    override val gameNewsSystemLabel = "Tin tức Bài Việt"
    override val gameNewsMissionHeader = "Nhiệm vụ mới từ trò chơi"
    override val gameNewsEventHeader = "Sự kiện đang diễn ra"
    override val gameNewsRankHeader = "Quy tắc lên Rank hiện hành"
    override val playerDetailTitle = "Chi Tiết Người Chơi"
    override val playerDetailTapHint = "Nhấn ảnh để xem hồ sơ"
    override val rankCriteriaProgressLabel = "Điều kiện đã đáp ứng"
    override val winRateChartTitle = "Biểu Đồ Tỉ Lệ Thắng"
    override val totalMatchesStat = "Tổng số trận"
    override val winsStat = "Trận thắng"
    override val lossesStat = "Trận thua"
    override val winStreakStat = "Chuỗi thắng"
    override val noChartDataHint = "Chưa có dữ liệu trận đấu. Hãy chơi để ghi nhận tỉ lệ thắng!"
    override val winRateByGameTitle = "Tỉ lệ thắng theo trò chơi"
    override val matchHistoryTableTitle = "Lịch Sử Đấu Bản Thân"
    override val tableColGame = "Trò chơi"
    override val tableColResult = "Kết quả"
    override val tableColPoints = "Điểm"
    override val tableColTime = "Thời gian"
    override val resultWinBadge = "Thắng"
    override val resultLossBadge = "Thua"
    override val incompleteDailyMissionsTitle = "Nhiệm Vụ Hằng Ngày & Mới"
    override val currentRankMissionTitle = "Nhiệm Vụ Lên Rank Hiện Tại"
    override val playerIdLabel = "Mã ID"
    override val copyIdSuccess = "Đã sao chép mã ID"
    override val coPlayerAccountTitle = "Thông Tin Người Chơi"
    override val sendFriendRequestBtn = "Gửi lời mời kết bạn"
    override val botOpponentNoProfileNote = "Người chơi máy không có hồ sơ tài khoản."
}

object AppStringsEn : AppStrings {
    override val isVietnamese = false
    override val appName = "Bài Việt"
    override val tagline = "Modern Vietnamese Card Suite • Points-only ranking, no virtual currency"
    override val signInWithGoogle = "Sign in with Google"
    override val playOfflineGuest = "Play Offline (vs AI Bots)"
    override val authSecurityNote = "Protected securely via Google Sign-In & Cloud Firestore."
    override val noVirtualCurrencyNote = "100% wholesome entertainment — ranking points only, no virtual currency or wagering."
    override val navPlay = "Tables"
    override val navFriends = "Friends"
    override val navSocial = "Rankings"
    override val navRewards = "Rewards"
    override val navProfile = "Settings"
    override val offlineVsBot = "Offline Practice vs AI"
    override val onlineRooms = "Online Multiplayer Rooms"
    override val difficultyLabel = "AI Difficulty"
    override val beginnerGuide = "Beginner Guide"
    override val playNow = "Start Table"
    override val chooseGameTitle = "Choose a Game"
    override val enterTableCodeBtn = "Enter Table Code"
    override val openRoomsScreenBtn = "Enter Table Code & Active Tables"
    override val enterCodeAndPlay = "Join"
    override val activeTablesTitle = "Active Tables"
    override val createTableTitle = "Create Table"
    override val playWithBotOption = "Play vs AI"
    override val playWithBotDesc = "Instant match vs AI bots"
    override val playWithFriendsOption = "Play with Friends"
    override val playWithFriendsDesc = "Create online room & share code"
    override val startFriendTable = "Create Friend Table"
    override val createRoom = "Create Room"
    override val joinByCode = "Join by Code"
    override val enterRoomCode = "Enter room code (e.g. BV4829)"
    override val roomNameHint = "Room name"
    override val publicRoom = "Public"
    override val privateRoom = "Private (Code)"
    override val maxPlayers = "Players"
    override val betPointsHint = "Bet points (0 - 1000)"
    override val betPointsLabel = "Bet"
    override val create = "Create"
    override val join = "Join"
    override val cancel = "Cancel"
    override val close = "Close"
    override val waitingPlayers = "Online Waiting Room"
    override val addBot = "Add Bot"
    override val removeBotLabel = "Remove"
    override val swipeDeleteBotHint = "Swipe left on a bot to remove"
    override val inviteFriendsBtn = "+ Invite"
    override val inviteDialogTitle = "Invite Players"
    override val inviteSearchHint = "Search player name..."
    override val inviteFriendsSection = "Friends List"
    override val invitePublicSection = "Public Players"
    override val inviteEmptySearch = "No matching players available."
    override val inviteActionBtn = "Invite"
    override val invitedSuccessPrefix = "Sent table invite to:"
    override val startMatch = "Start Match"
    override val leaveRoom = "Leave Table"
    override val waitingRoomBtn = "Waiting Room"
    override val activeRoomGuardTitle = "Currently at a Table"
    override val activeRoomGuardBody = "You are currently in table %1\$s (Code: %2\$s). Please leave the table before choosing a new game."
    override val leaveTableToChooseBtn = "Leave Table"
    override val stayAndEnterTableBtn = "Stay in Table"
    override val activeTableBannerLabel = "Currently at table"
    override val reenterTableBtn = "Rejoin"
    override val waitingHostRematch = "Waiting for host to deal a new match..."
    override val roomStatusWaiting = "Waiting"
    override val roomStatusPlaying = "Playing"
    override val roomStatusFinished = "Finished"
    override val deleteRoom = "Delete"
    override val swipeDeleteRoomHint = "Swipe left on rooms you created to delete"
    override val roomCreatorBadge = "Creator"
    override val roomCodeLabel = "Room Code"
    override val copyCodeSuccess = "Room code copied"
    override val dealCards = "Deal Cards"
    override val dealingCards = "Dealing cards..."
    override val moveLeft = "Left"
    override val moveRight = "Right"
    override val layPhom = "Lay Melds"
    override val attachPhomHint = "Tap highlighted meld to attach card"
    override val declareSam = "Declare Sam"
    override val baCayDealer = "Dealer"
    override val tapToPeek = "Tap cards to peek"
    override val playCards = "Play"
    override val passTurn = "Pass"
    override val sortHand = "Sort"
    override val drawCard = "Draw"
    override val eatCard = "Claim"
    override val revealCards = "Reveal"
    override val newMatch = "New Deal"
    override val backToLobby = "Lobby"
    override val yourTurn = "Your turn"
    override val waitingTurn = "Waiting"
    override val victory = "Victory!"
    override val defeat = "Match Complete"
    override val pointsEarned = "Points Earned"
    override val chatPlaceholder = "Message table..."
    override val send = "Send"
    override val chatTab = "Live Chat"
    override val quickChats = listOf("Hello everyone!", "Your move!", "Great play!", "Good luck!")
    override val leaderboardTab = "Leaderboard"
    override val weeklyRank = "Weekly"
    override val allTimeRank = "All-Time"
    override val friendsOpponentsTab = "Friends & Opponents"
    override val matchLogTab = "Match Logs"
    override val addFriend = "Add Friend"
    override val friendBadge = "Friend"
    override val matchesLabel = "matches"
    override val winsLabel = "wins"
    override val dailyCheckIn = "Daily Check-In"
    override val dailyCheckInDesc = "Open the app and tap Claim once per day to earn +25 ranking points."
    override val claimed = "Claimed"
    override val claim = "Claim"
    override val dailyMissions = "Daily Missions"
    override val missionsAndEventsTab = "Today & Events"
    override val missionHistoryTab = "Mission History"
    override val dailyResetHint = "Resets once daily"
    override val missionHistorySummaryTitle = "Mission Summary"
    override val missionsCompletedLabel = "missions"
    override val activeDaysLabel = "days"
    override val emptyMissionHistory = "No mission history yet. Complete daily missions to save your record!"
    override val allDailyMissionsClaimed = "All missions for today have been completed and claimed. View them in Mission History!"
    override val unclaimedExpiredLabel = "Unclaimed"
    override val holidayEvents = "Seasonal & Holiday Events"
    override val rankPromotionMissions = "Rank Promotion Missions"
    override val minorRankUpBadge = "Minor Rank"
    override val majorRankUpBadge = "Major Rank"
    override val minorRankUpTitle = "Minor Rank Promotion"
    override val minorRankUpDesc = "Advance 1 sub-tier within a rank (e.g. Bronze III to II) to earn +50 pts."
    override val majorRankUpTitle = "Major Rank Promotion"
    override val majorRankUpDesc = "Advance to a higher major rank (e.g. Bronze to Silver) to earn +100 pts."
    override val rankUpReadyToClaimPrefix = "Ready to claim:"
    override val rankUpClaimedCountPrefix = "Claimed:"
    override val rankUpTimesSuffix = "times"
    override val rankUpNextTargetPrefix = "Next target:"
    override val rankUpQualifiedBadge = "Ready to claim"
    override val rankUpLockedPrevHint = "Reach previous rank first"
    override val rankSeqWaitPrevStep = "Complete previous step first"
    override val profileCustomize = "Customize Profile"
    override val editProfileDesc = "Edit Profile"
    override val maxRankLabel = "Max"
    override val rankCriteriaTitle = "Rank Up Requirements"
    override val rankReqPoints = "Ranking Points"
    override val rankReqWinRate = "Win Rate ≥ 50%"
    override val rankReqStreak = "5+ Win Streak"
    override val displayNameLabel = "Display Name"
    override val saveProfile = "Save Profile"
    override val chooseAvatar = "Profile Photo"
    override val pickPhotoFromDevice = "Choose from Device"
    override val takePhoto = "Take Photo"
    override val cameraPermissionDenied = "Camera permission is required to take a profile photo."
    override val avatarUpdatedHint = "New photo selected — tap Save Profile to apply."
    override val photoLoadError = "Could not load the selected photo. Please try again."
    override val chooseFrame = "Choose Frame"
    override val chooseTitle = "Choose Title"
    override val achievements = "Unique Achievements"
    override val settings = "Settings & Cloud Sync"
    override val languageLabel = "Language"
    override val notificationsLabel = "Push Notifications & Alerts"
    override val notificationsDesc = "Receive daily mission reminders, events, friend requests, and table invites."
    override val testNotification = "Test Alert"
    override val cloudSyncTitle = "Cross-Device Cloud Sync"
    override val syncNow = "Sync Now"
    override val pendingSyncPrefix = "Pending offline matches to sync:"
    override val syncedAll = "All data safely synced to cloud"
    override val showOnLeaderboard = "Show on Public Leaderboard"
    override val signOut = "Sign Out"
    override val emptyRooms = "No public rooms yet. Create a room and share the code with friends!"
    override val emptyMatchLogs = "No match logs yet. Finish a game to record detailed stats."
    override val emptyOpponents = "No opponent history yet. Play online to record encounters."
    override val invalidMoveMsg = "Selected cards do not form a valid or stronger combination!"
    override val loadingText = "Loading..."
    override val retry = "Retry"
    override val adminPasswordTitle = "Admin Verification"
    override val adminPasswordDesc = "Enter the admin passcode to configure missions and rank criteria."
    override val adminPasswordHint = "Enter admin passcode"
    override val adminUnlock = "Unlock"
    override val adminWrongPassword = "Incorrect passcode."
    override val adminPanelTitle = "Game Admin Config"
    override val adminMissionsTab = "Add Missions"
    override val adminRankTab = "Rank Criteria"
    override val adminMissionTitleViHint = "Mission Title (Vietnamese)"
    override val adminMissionTitleEnHint = "Mission Title (English - optional)"
    override val adminMissionMetricLabel = "Progress Metric"
    override val adminMetricGames = "Matches Played"
    override val adminMetricWins = "Matches Won"
    override val adminMetricChats = "Room Messages"
    override val adminMissionTargetHint = "Target Count"
    override val adminMissionRewardHint = "Reward Points"
    override val adminDifficultyLabel = "Difficulty"
    override val adminAddMissionBtn = "Add Mission for All Players"
    override val adminCustomMissionsHeader = "Added Custom Missions"
    override val adminNoCustomMissions = "No custom missions added yet."
    override val adminMissionAddedMsg = "Added new mission across the whole game!"
    override val adminRankSavedMsg = "Updated global rank promotion criteria!"
    override val adminMinWinRateHint = "Minimum Win Rate (%)"
    override val adminMinWinStreakHint = "Minimum Consecutive Wins"
    override val adminRankThresholdsHeader = "Rank Tier Point Thresholds"
    override val adminResetDefaultsBtn = "Reset Default"
    override val adminSaveRankBtn = "Save Rank Criteria"
    override val friendsScreenTitle = "Friends"
    override val confirmedFriendsTab = "Confirmed Friends"
    override val findFriendsTab = "Find & Add"
    override val searchPlayersHint = "Search by player name or ID..."
    override val sendFriendInviteBtn = "Add Friend"
    override val friendInviteSentBadge = "Invite Sent"
    override val friendInviteSentToast = "Friend request sent! Waiting for confirmation."
    override val alreadyFriendsToast = "You are already confirmed friends."
    override val alreadyPendingToast = "A friend request is already pending confirmation."
    override val friendAcceptedToast = "Friend request confirmed!"
    override val friendDeclinedToast = "Friend request declined."
    override val friendRemovedToast = "Removed friend / cancelled request."
    override val removeFriendBtn = "Unfriend"
    override val cancelInviteBtn = "Cancel"
    override val confirmBtn = "Confirm"
    override val declineBtn = "Decline"
    override val emptyConfirmedFriends = "No confirmed friends yet. Switch to Find & Add to send a friend invite!"
    override val emptyFindFriends = "No matching players found."
    override val notificationsTitle = "Notifications & Invites"
    override val notifFilterAll = "All"
    override val notifFilterRoomInvites = "Tables"
    override val notifFilterFriendInvites = "Friends"
    override val notifFilterGameNews = "Game News"
    override val notifRoomInviteDesc = "invited you to join table"
    override val notifFriendInviteDesc = "sent you a friend request"
    override val notifEmptyAll = "No new notifications or invitations right now."
    override val notifInviteDeclinedToast = "Room invitation declined."
    override val notifRoomDeletedBadge = "Table deleted"
    override val invitedPendingBadge = "Invited"
    override val roomInviteNoteHint = "Invitation goes to their Notifications inbox. They must confirm before joining."
    override val gameNewsSystemLabel = "Bai Viet News"
    override val gameNewsMissionHeader = "New Game Mission Added"
    override val gameNewsEventHeader = "Live Event"
    override val gameNewsRankHeader = "Current Rank Promotion Rules"
    override val playerDetailTitle = "Player Details"
    override val playerDetailTapHint = "Tap photo for details"
    override val rankCriteriaProgressLabel = "Criteria met"
    override val winRateChartTitle = "Win Rate Chart"
    override val totalMatchesStat = "Total matches"
    override val winsStat = "Wins"
    override val lossesStat = "Losses"
    override val winStreakStat = "Win streak"
    override val noChartDataHint = "No match data yet. Play matches to see your win rate!"
    override val winRateByGameTitle = "Win rate by game"
    override val matchHistoryTableTitle = "Personal Match History"
    override val tableColGame = "Game"
    override val tableColResult = "Result"
    override val tableColPoints = "Pts"
    override val tableColTime = "Time"
    override val resultWinBadge = "Win"
    override val resultLossBadge = "Loss"
    override val incompleteDailyMissionsTitle = "Incomplete & New Daily Missions"
    override val currentRankMissionTitle = "Current Rank Promotion Mission"
    override val playerIdLabel = "ID"
    override val copyIdSuccess = "Player ID copied"
    override val coPlayerAccountTitle = "Player Account"
    override val sendFriendRequestBtn = "Send Friend Request"
    override val botOpponentNoProfileNote = "AI players do not have user accounts."
}

val LocalAppStrings = staticCompositionLocalOf<AppStrings> { AppStringsVi }
