package com.example.ui.i18n

import androidx.compose.runtime.staticCompositionLocalOf
import com.example.ui.theme.AppThemePreset

interface AppStrings {
    val appName: String
    // Locked-in core glossary
    val beam: String
    val nearbyMesh: String
    val meshRoom: String
    val unifiedSync: String
    val scan: String
    val create: String
    val catalog: String
    val imageSearch: String
    val quickEdit: String
    val pullDownLock: String
    val hiddenItems: String
    val hiddenNumbers: String
    val smartSearch: String
    val typoTolerance: String
    val adminMaintenance: String
    val appearance: String
    val analytics: String
    val admin: String
    val cloneAdmin: String
    val cashier: String
    val peer: String
    val register: String
    val fallbackCode: String
    val keywords: String
    val backup: String
    val restore: String
    // Common actions & labels
    val cancel: String
    val close: String
    val back: String
    val delete: String
    val save: String
    val edit: String
    val confirm: String
    val ok: String
    val done: String
    val apply: String
    val remove: String
    val selected: String
    val category: String
    val categories: String
    val settings: String
    // Phase 1: Settings language switcher & confirmation dialog
    val languageSectionTitle: String
    val languageRowLabel: String
    val languageEnglishLabel: String
    val languageArabicLabel: String
    val languageConfirmSwitchToArabicTitle: String
    val languageConfirmSwitchToArabicBody: String
    val languageConfirmSwitchToArabicAction: String
    val languageConfirmSwitchToEnglishTitle: String
    val languageConfirmSwitchToEnglishBody: String
    val languageConfirmSwitchToEnglishAction: String
    val languageConfirmCancel: String
    // Phase 2: Main POS Screen
    val searchHint: String
    val searchShortHint: String
    val clearSearchDesc: String
    val allCategory: String
    val itemsLabel: String
    val loadMoreLabel: String
    val categoryPrefix: String
    val tapToBrowseCategory: String
    val noMatchesInCategory: String
    val otherCategories: String
    val navMore: String
    val emptyCatalogTitle: String
    val showAll: String
    val createItem: String
    val editItem: String
    val sortPrefix: String
    val sortMostUsed: String
    val sortNewest: String
    val sortOldest: String
    val sortName: String
    val toggleSortOptionsDesc: String
    val manageCategories: String
    val deleteDuplicateBarcodes: String
    val updateDownloadingPrefix: String
    val updateFailed: String
    val updateReadyTapToInstall: String
    val updateAvailableTapToDownload: String
    // Phase 2: Item Detail Modal
    val itemNoteTitle: String
    val viewNote: String
    val deleteItemTitle: String
    val confidential: String
    val locked: String
    val holdXToClose: String
    val noteCopied: String
    val nameCopied: String
    val priceCopied: String
    val barcodeCopied: String
    // Phase 2: Create / Edit Item Modal
    val itemName: String
    val barcodeNumber: String
    val price: String
    val pricePlaceholder: String
    val notes: String
    val notesPlaceholder: String
    val selectCategory: String
    val chooseCategoryDesc: String
    val createNew: String
    val uploadImage: String
    val camera: String
    val removeImage: String
    val removeImageTitle: String
    val removeImageBody: String
    val restrictSync: String
    val cropAndRotateImage: String
    val rotate90: String
    val resetCrop: String
    val tightCrop: String
    val cropZoom: String
    val noBarcodeInImage: String
    val couldNotLoadImage: String
    val enterItemNameError: String
    val enterOrScanBarcodeError: String
    val scanBarcodeWithCameraDesc: String
    val scanBarcodeFromSavedImageDesc: String
    val productImageDesc: String
    val cropOrRotateImageDesc: String
    val editedImagePreviewDesc: String
    // Phase 2: Camera Scanner, Visual Search & Duplicates
    val scanQrCode: String
    val scanBarcode: String
    val allowCamera: String
    val scannerPausedTitle: String
    val scannerPausedBody: String
    val resumeScanner: String
    val verifyingPrefix: String
    val scanFromSavedImage: String
    val qrOrRoomCode: String
    val couldNotDetectBarcodeInImage: String
    val turnOffFlashlightDesc: String
    val turnOnFlashlightDesc: String
    val capture: String
    val savedImage: String
    val noDuplicateBarcodesBody: String
    val viewDuplicates: String
    val hideDuplicates: String
    // Phase 2: Categories, Multi-Select & Import Backup
    val categoryName: String
    val createCategory: String
    val editCategory: String
    val categoryIcon: String
    val saveChanges: String
    val deleteCategoryTitle: String
    val deleteSelectedItemsTitle: String
    val confirmCategoryAssignTitle: String
    val allNoSpecificCategory: String
    val newCategory: String
    val move: String
    val importBackupBody: String
    val overrideAction: String
    val addToExistingAction: String
    val deleteAndOverrideTitle: String
    val deleteAndOverrideAction: String
    val importStatsOtherRegisterHint: String
    val importStatsSameDeviceHint: String
    // Phase 3: Experimental Features
    val extraSettings: String
    val hiddenBarcode: String
    val hiddenBarcodeNumber: String
    val enterBarcodeNumberPlaceholder: String
    // Phase 3: Analytics
    val statistics: String
    val weekly: String
    val daily: String
    val topItems: String
    val jumpToCurrentWeek: String
    val dailyScansColumnGraph: String
    val tapDayColumnHint: String
    val tapToPickDate: String
    val totalScans: String
    val scansRecorded: String
    val products: String
    val uniqueScanned: String
    val noScanTelemetryForDate: String
    val unnamedProduct: String
    // Phase 3: Admin Item Maintenance
    val itemMaintenance: String
    val deleteItemTab: String
    val editOverwriteTab: String
    val targetBarcodeToDelete: String
    val enterBarcodePlaceholder: String
    val alsoApplyOnThisRegister: String
    val issueDeleteCall: String
    val currentBarcodeTargetItem: String
    val selectFieldsToOverwrite: String
    val fieldBarcode: String
    val fieldName: String
    val fieldNote: String
    val newBarcode: String
    val enterNewBarcodePlaceholder: String
    val newItemName: String
    val enterItemNamePlaceholder: String
    val typeOrPickCategoryPlaceholder: String
    val newPrice: String
    val enterPriceBlankClears: String
    val newNote: String
    val enterNoteBlankClears: String
    val issueEditCall: String
    val activeCallsLabel: String
    val clearResponded: String
    val noActiveCallsBody: String
    val dismissCall: String
    val keepActive: String
    val dismissCallTitle: String
    val targetLabel: String
    val oldLabel: String
    val newLabel: String
    val receiversLabel: String
    val noRegistersResponded: String
    val appliedDoneLabel: String
    val noneYet: String
    val notFoundPendingLabel: String
    val noneLabel: String
    val notFoundLabel: String
    val pendingLabel: String
    val catalogIsEmpty: String
    val noMatchingItems: String
    val untitledItem: String
    // Phase 3: Settings, Advanced Settings, Recently Deleted & Keywords
    val themeColor: String
    val lightMode: String
    val lightLabel: String
    val darkLabel: String
    val catalogSettings: String
    val itemNotes: String
    val deviceAndHardware: String
    val registerName: String
    val meshRoomStore: String
    val meshStatus: String
    val onlineLabel: String
    val offlineLabel: String
    val vibrations: String
    val soundEffects: String
    val guide: String
    val advancedSettings: String
    val checkForUpdates: String
    val exportAction: String
    val importAction: String
    val about: String
    val developedBy: String
    val scanAnalyticsAndStats: String
    val searchTypoCharCount: String
    val exactMatchOption: String
    val showCategorySearchShortcuts: String
    val beamAutoTurnOff: String
    val neverLabel: String
    val neverStayOn: String
    val smartPhotoLoading: String
    val scanCountSchedule: String
    val activeShiftWindow: String
    val selectShiftStartTime: String
    val selectShiftEndTime: String
    val recentlyDeleted: String
    val autoCheckUpdates: String
    val noRecentlyDeletedItems: String
    val selectAction: String
    val restoreAll: String
    val deleteAll: String
    val noneSelection: String
    val deletePermanentlyTitle: String
    val newAction: String
    val noKeywordGroupsYet: String
    val newKeywordGroup: String
    val editKeywordGroup: String
    val deleteKeywordGroupTitle: String
    val deleteKeywordGroupsTitle: String
    val searchKeywordsPlaceholder: String
    val updateAction: String
    val addAction: String
    val tapWordToEditHint: String
    val addAtLeastOneWordHint: String
    val alsoInAnotherGroupPrefix: String
    // Phase 4: Nearby Mesh
    val offlineP2pMesh: String
    val p2pClusterActive: String
    val meshDisabledHint: String
    val discoveredRegisters: String
    val liveLabel: String
    val offlineBeamTurnedOff: String
    val turnOnOfflineBeam: String
    val searchingNearbyRegisters: String
    val selectAll: String
    val clearAction: String
    val quickBeam: String
    val textOrMessage: String
    val viewOnly: String
    val beamTray: String
    val showAction: String
    val renameRegisterHint: String
    val deviceNameLabel: String
    val beamBarcode: String
    val meshTurnedOff: String
    val turnOnMesh: String
    val noRegistersConnected: String
    val bringAnotherDeviceHint: String
    val selectDestinationRegister: String
    val broadcastToAll: String
    val peerRegister: String
    val viewOnlyBanner: String
    val alreadyInCatalog: String
    val allInCatalog: String
    val saveToCatalog: String
    val receivedHistory: String
    val noReceivedBeamsYet: String
    val receivedBeamsEmptyHint: String
    val backToMesh: String
    // Phase 4: Mesh Room
    val roomSetupIntro: String
    val registerNameCharsLabel: String
    val scanQrToJoin: String
    val type12CharCode: String
    val roomStoreCodeLabel: String
    val joinWithCode: String
    val createPeerRoom: String
    val createManagedStore: String
    val pasteAdminBackupKey: String
    val adminClonePayload: String
    val continueToSetPin: String
    val peerRoomQrCode: String
    val scanFromAnotherRegister: String
    val roomCodeLabel: String
    val leaveRoom: String
    val leaveStore: String
    val cashierSecurityNotice: String
    val storeRegisters: String
    val cashierJoinQrBtn: String
    val cloneAdminQrBtn: String
    val rotateStoreCode: String
    val rotateStoreCodeHint: String
    val changePin: String
    val setLocalAdminPinTitle: String
    val setLocalAdminPinSubtitle: String
    val createStoreAction: String
    val cloneAdminSetPinTitle: String
    val cloneAdminSetPinSubtitle: String
    val activateAdminAction: String
    val enterAdminPin: String
    val confirmAdminPin: String
    val cashierJoinQr: String
    val cloneAdminQr: String
    val scanOnCashierRegister: String
    val scanOn2ndAdminPhone: String
    val copyBackupKey: String
    val backupKeyCopied: String
    val leaveCurrentRoomTitle: String
    val leaveCurrentRoomBody: String
    val leaveAction: String
    val copyAction: String
    val copiedAction: String
    val localPinDigitsLabel: String
    val confirmPinLabel: String
    val localAdminPinLabel: String
    val incorrectPin: String
    val unlockAction: String
    val changeLocalAdminPinTitle: String
    val currentPinLabel: String
    val newPinDigitsLabel: String
    val noRegistersJoinedYet: String
    val adminBadge: String
    val bannedBadge: String
    val onlineNow: String
    val banAction: String
    val unbanAction: String
    // Phase 4: Unified Sync
    val unifiedMeshSync: String
    val syncTransmissionSummary: String
    val turnOnAction: String
    val peersLabel: String
    val targetDevice: String
    val allConnectedPeers: String
    val selectDataAttributesToSync: String
    val attrNames: String
    val attrItemPhotos: String
    val attrPrices: String
    val overwriteLabel: String
    val transmissionStatus: String
    val totalItemsSent: String
    val selectedAttributesTransmitted: String
    val forceOverwriteFlagsApplied: String
    val perDeviceStatus: String
    val syncAll: String
    val syncPeer: String
    val cancelSync: String
    val newBadge: String
    val diffBadge: String
    val localBadge: String
    val incomingBadge: String
    val itemPhoto: String
    val forceBadge: String
    val hasPhoto: String
    val noPhoto: String
    val newPhoto: String
    val declineAction: String
    val applyingEllipsis: String
    val forceOverwriteTag: String
    val softSuggestionTag: String
    val visualMatchColorVariant: String
    val retakePhoto: String
    val analyzingImage: String
    val noVisualMatchesTitle: String
    val noCatalogPhotosHint: String
    val cameraNotReadyError: String
    val visualAllCategoriesHint: String
    val showMoreMatches: String
    val tapToRecropHint: String
}

object EnglishStrings : AppStrings {
    override val appName = "Cashier POS"
    override val beam = "Beam"
    override val nearbyMesh = "Nearby Mesh"
    override val meshRoom = "Mesh Room"
    override val unifiedSync = "Sync"
    override val scan = "Scan"
    override val create = "Create"
    override val catalog = "Catalog"
    override val imageSearch = "Image Search"
    override val quickEdit = "Quick-Edit"
    override val pullDownLock = "Pull-Down Lock"
    override val hiddenItems = "Hidden Items"
    override val hiddenNumbers = "Hidden Numbers"
    override val smartSearch = "Smart Search"
    override val typoTolerance = "Typo Tolerance"
    override val adminMaintenance = "Data Maintenance"
    override val appearance = "Appearance"
    override val analytics = "Analytics"
    override val admin = "Admin"
    override val cloneAdmin = "Clone Admin"
    override val cashier = "Cashier"
    override val peer = "Peer"
    override val register = "Register"
    override val fallbackCode = "Fallback Code"
    override val keywords = "Keywords"
    override val backup = "Backup"
    override val restore = "Restore"
    override val cancel = "Cancel"
    override val close = "Close"
    override val back = "Back"
    override val delete = "Delete"
    override val save = "Save"
    override val edit = "Edit"
    override val confirm = "Confirm"
    override val ok = "OK"
    override val done = "Done"
    override val apply = "Apply"
    override val remove = "Remove"
    override val selected = "Selected"
    override val category = "Category"
    override val categories = "Categories"
    override val settings = "Settings"
    override val languageSectionTitle = "Language / اللغة"
    override val languageRowLabel = "Language / اللغة"
    override val languageEnglishLabel = "English"
    override val languageArabicLabel = "العربية"
    override val languageConfirmSwitchToArabicTitle = "التبديل إلى العربية؟"
    override val languageConfirmSwitchToArabicBody = "هل تريد تغيير لغة التطبيق إلى العربية؟"
    override val languageConfirmSwitchToArabicAction = "تبديل"
    override val languageConfirmSwitchToEnglishTitle = "Switch to English?"
    override val languageConfirmSwitchToEnglishBody = "Change the app language to English?"
    override val languageConfirmSwitchToEnglishAction = "Switch"
    override val languageConfirmCancel = "Cancel"
    override val searchHint = "Search name or barcode…"
    override val searchShortHint = "Search..."
    override val clearSearchDesc = "Clear search"
    override val allCategory = "All"
    override val itemsLabel = "Items"
    override val loadMoreLabel = "Load More (+50)"
    override val categoryPrefix = "Category:"
    override val tapToBrowseCategory = "Tap to browse category"
    override val noMatchesInCategory = "No matches in"
    override val otherCategories = "Other categories"
    override val navMore = "More"
    override val emptyCatalogTitle = "No Items Found"
    override val showAll = "Show All"
    override val createItem = "Create Item"
    override val editItem = "Edit Item"
    override val sortPrefix = "Sort:"
    override val sortMostUsed = "Most Used"
    override val sortNewest = "Newest"
    override val sortOldest = "Oldest"
    override val sortName = "Name"
    override val toggleSortOptionsDesc = "Toggle sort options"
    override val manageCategories = "Manage Categories"
    override val deleteDuplicateBarcodes = "Delete Duplicate Barcodes"
    override val updateDownloadingPrefix = "Downloading"
    override val updateFailed = "Update download failed"
    override val updateReadyTapToInstall = "ready — tap to install"
    override val updateAvailableTapToDownload = "available — tap to download"
    override val itemNoteTitle = "Item Note"
    override val viewNote = "View Note"
    override val deleteItemTitle = "Delete Item?"
    override val confidential = "Confidential"
    override val locked = "Locked"
    override val holdXToClose = "Hold X to close"
    override val noteCopied = "Note copied"
    override val nameCopied = "Name copied"
    override val priceCopied = "Price copied"
    override val barcodeCopied = "Barcode copied"
    override val itemName = "Item Name"
    override val barcodeNumber = "Barcode Number"
    override val price = "Price"
    override val pricePlaceholder = "e.g. 2500"
    override val notes = "Notes"
    override val notesPlaceholder = "Add a note for this item…"
    override val selectCategory = "Select Category"
    override val chooseCategoryDesc = "Choose Category"
    override val createNew = "Create new"
    override val uploadImage = "Upload Image"
    override val camera = "Camera"
    override val removeImage = "Remove Image"
    override val removeImageTitle = "Remove Image?"
    override val removeImageBody = "Are you sure you want to remove the selected image from this item?"
    override val restrictSync = "Restrict Sync"
    override val cropAndRotateImage = "Crop & Rotate Image"
    override val rotate90 = "Rotate 90°"
    override val resetCrop = "Reset Crop"
    override val tightCrop = "Tight Crop"
    override val cropZoom = "Crop Zoom"
    override val noBarcodeInImage = "No barcode found in the selected image"
    override val couldNotLoadImage = "Could not load the selected image"
    override val enterItemNameError = "Enter an item name"
    override val enterOrScanBarcodeError = "Enter or scan a barcode"
    override val scanBarcodeWithCameraDesc = "Scan barcode with camera"
    override val scanBarcodeFromSavedImageDesc = "Scan barcode from saved image"
    override val productImageDesc = "Product image (tap to crop or rotate)"
    override val cropOrRotateImageDesc = "Crop or rotate image"
    override val editedImagePreviewDesc = "Edited image preview"
    override val scanQrCode = "Scan QR Code"
    override val scanBarcode = "Scan Barcode"
    override val allowCamera = "Allow Camera"
    override val scannerPausedTitle = "Scanner Paused (Battery Saver)"
    override val scannerPausedBody = "Camera was paused after 60s idle to save battery."
    override val resumeScanner = "Resume Scanner"
    override val verifyingPrefix = "Verifying:"
    override val scanFromSavedImage = "Scan from Saved Image"
    override val qrOrRoomCode = "QR / Room Code"
    override val couldNotDetectBarcodeInImage = "Could not detect a barcode in that image"
    override val turnOffFlashlightDesc = "Turn off flashlight"
    override val turnOnFlashlightDesc = "Turn on flashlight"
    override val capture = "Capture"
    override val savedImage = "Saved Image"
    override val noDuplicateBarcodesBody = "There are 0 duplicate barcodes in your catalog."
    override val viewDuplicates = "View Duplicates"
    override val hideDuplicates = "Hide Duplicates"
    override val categoryName = "Category Name"
    override val createCategory = "Create Category"
    override val editCategory = "Edit Category"
    override val categoryIcon = "Category Icon"
    override val saveChanges = "Save Changes"
    override val deleteCategoryTitle = "Delete Category?"
    override val deleteSelectedItemsTitle = "Delete Selected Items?"
    override val confirmCategoryAssignTitle = "Confirm Category Assignment?"
    override val allNoSpecificCategory = "All (No Specific Category)"
    override val newCategory = "New Category"
    override val move = "Move"
    override val importBackupBody = "Do you want to add these barcodes to your existing catalog or override existing barcodes?"
    override val overrideAction = "Override"
    override val addToExistingAction = "Add to Existing"
    override val deleteAndOverrideTitle = "Delete Existing Items & Override?"
    override val deleteAndOverrideAction = "Delete & Override"
    override val importStatsOtherRegisterHint =
        "From another register — leave off to copy items only without mixing stats. Duplicates are always skipped."
    override val importStatsSameDeviceHint =
        "Restores your scan history & top items safely without duplicates."
    override val extraSettings = "Extra Settings"
    override val hiddenBarcode = "Hidden Barcode"
    override val hiddenBarcodeNumber = "Hidden Barcode Number"
    override val enterBarcodeNumberPlaceholder = "Enter barcode number…"
    override val statistics = "Statistics"
    override val weekly = "Weekly"
    override val daily = "Daily"
    override val topItems = "Top Items"
    override val jumpToCurrentWeek = "Jump to Current Week"
    override val dailyScansColumnGraph = "Daily Scans Column Graph"
    override val tapDayColumnHint = "Tap on any day column to view its detailed breakdown"
    override val tapToPickDate = "Tap to pick date"
    override val totalScans = "Total Scans"
    override val scansRecorded = "Scans recorded"
    override val products = "Products"
    override val uniqueScanned = "Unique scanned"
    override val noScanTelemetryForDate = "No scan telemetry for this date"
    override val unnamedProduct = "Unnamed Product"
    override val itemMaintenance = "Item Maintenance"
    override val deleteItemTab = "Delete Item"
    override val editOverwriteTab = "Edit / Overwrite"
    override val targetBarcodeToDelete = "Target Barcode to Delete"
    override val enterBarcodePlaceholder = "Enter barcode"
    override val alsoApplyOnThisRegister = "Also apply on this register"
    override val issueDeleteCall = "Issue Delete Call"
    override val currentBarcodeTargetItem = "Current Barcode (Target Item)"
    override val selectFieldsToOverwrite = "Select Fields to Overwrite"
    override val fieldBarcode = "Barcode"
    override val fieldName = "Name"
    override val fieldNote = "Note"
    override val newBarcode = "New Barcode"
    override val enterNewBarcodePlaceholder = "Enter new barcode"
    override val newItemName = "New Item Name"
    override val enterItemNamePlaceholder = "Enter item name"
    override val typeOrPickCategoryPlaceholder = "Type or pick category (blank clears)"
    override val newPrice = "New Price"
    override val enterPriceBlankClears = "Enter price (leave blank to clear)"
    override val newNote = "New Note"
    override val enterNoteBlankClears = "Enter note (leave blank to clear)"
    override val issueEditCall = "Issue Edit Call"
    override val activeCallsLabel = "Active Calls"
    override val clearResponded = "Clear Responded"
    override val noActiveCallsBody = "No active maintenance calls queued. Commands issued above will appear here and sync to peers."
    override val dismissCall = "Dismiss Call"
    override val keepActive = "Keep Active"
    override val dismissCallTitle = "Dismiss Maintenance Call?"
    override val targetLabel = "Target"
    override val oldLabel = "Old"
    override val newLabel = "New"
    override val receiversLabel = "Receivers"
    override val noRegistersResponded = "No registers have responded yet."
    override val appliedDoneLabel = "Applied / Done"
    override val noneYet = "None yet"
    override val notFoundPendingLabel = "Not Found / Pending"
    override val noneLabel = "None"
    override val notFoundLabel = "Not Found"
    override val pendingLabel = "Pending"
    override val catalogIsEmpty = "Catalog is empty"
    override val noMatchingItems = "No matching items"
    override val untitledItem = "Untitled Item"
    override val themeColor = "Theme Color"
    override val lightMode = "Display Mode"
    override val lightLabel = "Light"
    override val darkLabel = "Dark"
    override val catalogSettings = "Catalog Settings"
    override val itemNotes = "Item Notes"
    override val deviceAndHardware = "Device & Hardware"
    override val registerName = "Register Name"
    override val meshRoomStore = "Mesh Room / Store"
    override val meshStatus = "Mesh Status"
    override val onlineLabel = "Online"
    override val offlineLabel = "Offline"
    override val vibrations = "Vibrations"
    override val soundEffects = "Sound Effects"
    override val guide = "Guide"
    override val advancedSettings = "Advanced Settings"
    override val checkForUpdates = "Check for Updates"
    override val exportAction = "Export"
    override val importAction = "Import"
    override val about = "About"
    override val developedBy = "developed by Mohaimen0"
    override val scanAnalyticsAndStats = "Scan Analytics & Statistics"
    override val searchTypoCharCount = "Search Typo Character Count"
    override val exactMatchOption = "0 (Exact match)"
    override val showCategorySearchShortcuts = "Show Category Search Shortcuts"
    override val beamAutoTurnOff = "Beam Auto-Turn Off"
    override val neverLabel = "Never"
    override val neverStayOn = "Never (Stay On)"
    override val smartPhotoLoading = "Smart Photo Loading"
    override val scanCountSchedule = "Scan Count Schedule"
    override val activeShiftWindow = "Active Shift Window"
    override val selectShiftStartTime = "Select Shift Start Time"
    override val selectShiftEndTime = "Select Shift End Time"
    override val recentlyDeleted = "Recently Deleted"
    override val autoCheckUpdates = "Auto-Check Updates"
    override val noRecentlyDeletedItems = "No recently deleted items."
    override val selectAction = "Select"
    override val restoreAll = "Restore All"
    override val deleteAll = "Delete All"
    override val noneSelection = "None"
    override val deletePermanentlyTitle = "Delete Permanently?"
    override val newAction = "New"
    override val noKeywordGroupsYet = "No keyword groups yet. Link equivalent words so search finds all of them."
    override val newKeywordGroup = "New Keyword Group"
    override val editKeywordGroup = "Edit Keyword Group"
    override val deleteKeywordGroupTitle = "Delete Keyword Group?"
    override val deleteKeywordGroupsTitle = "Delete Keyword Groups?"
    override val searchKeywordsPlaceholder = "Search keywords…"
    override val updateAction = "Update"
    override val addAction = "Add"
    override val tapWordToEditHint = "Tap a word to edit it in the box above."
    override val addAtLeastOneWordHint = "Add at least one word to save this group."
    override val alsoInAnotherGroupPrefix = "Also in another group:"
    override val offlineP2pMesh = "Offline Mesh"
    override val p2pClusterActive = "Mesh Active"
    override val meshDisabledHint = "Mesh Disabled (Enable in Settings or hold Mesh icon)"
    override val discoveredRegisters = "Discovered Registers"
    override val liveLabel = "Live"
    override val offlineBeamTurnedOff = "Offline Beam is currently turned off."
    override val turnOnOfflineBeam = "Turn On Offline Beam"
    override val searchingNearbyRegisters = "Searching for nearby registers…\nMake sure other devices also have Mesh enabled."
    override val selectAll = "Select All"
    override val clearAction = "Clear"
    override val quickBeam = "Quick Beam"
    override val textOrMessage = "Text / Message"
    override val viewOnly = "View-Only"
    override val beamTray = "Beam Tray"
    override val showAction = "Show"
    override val renameRegisterHint = "Enter a name to identify this register on the mesh (3 to 12 characters, e.g. Counter 1)."
    override val deviceNameLabel = "Device Name"
    override val beamBarcode = "Beam Barcode"
    override val meshTurnedOff = "Mesh Network is currently turned off."
    override val turnOnMesh = "Turn On Mesh"
    override val noRegistersConnected = "No registers connected to beam to yet."
    override val bringAnotherDeviceHint = "Bring another device running the Cashier POS app nearby with Mesh enabled."
    override val selectDestinationRegister = "Select Destination Register:"
    override val broadcastToAll = "Broadcast to All"
    override val peerRegister = "Peer Register"
    override val viewOnlyBanner = "View-Only Beam • Saving & Screenshots Disabled"
    override val alreadyInCatalog = "Already in Catalog"
    override val allInCatalog = "All in Catalog"
    override val saveToCatalog = "Save to Catalog"
    override val receivedHistory = "Received History"
    override val noReceivedBeamsYet = "No received beams yet"
    override val receivedBeamsEmptyHint = "Barcodes and notes beamed from other registers will be saved here automatically."
    override val backToMesh = "Back to Mesh"
    override val roomSetupIntro = "Choose how this register connects offline with nearby devices. Only devices sharing the same room code discover each other."
    override val registerNameCharsLabel = "Register Name (3–12 chars)"
    override val scanQrToJoin = "Scan QR to Join Room / Store"
    override val type12CharCode = "Type 12-Char Code Instead"
    override val roomStoreCodeLabel = "Room / Store Code"
    override val joinWithCode = "Join with Code"
    override val createPeerRoom = "Create Peer Room (No Admin)"
    override val createManagedStore = "Create Managed Store (Admin)"
    override val pasteAdminBackupKey = "Paste Admin Backup Key"
    override val adminClonePayload = "Admin Clone Payload"
    override val continueToSetPin = "Continue to Set Local PIN"
    override val peerRoomQrCode = "Peer Room QR Code"
    override val scanFromAnotherRegister = "Scan from another register to join"
    override val roomCodeLabel = "Room Code"
    override val leaveRoom = "Leave Room"
    override val leaveStore = "Leave Store"
    override val cashierSecurityNotice = "Remote item maintenance and View-Only restrictions are accepted strictly when signed by your Store Admin."
    override val storeRegisters = "Store Registers"
    override val cashierJoinQrBtn = "Cashier Join QR & Code (PIN)"
    override val cloneAdminQrBtn = "Clone Admin QR / Backup (PIN)"
    override val rotateStoreCode = "Rotate Store Code"
    override val rotateStoreCodeHint = "Generates a new discovery code and pushes it to currently online registers. Requires 2 taps with a 3-second safety timer."
    override val changePin = "Change PIN"
    override val setLocalAdminPinTitle = "Set Local Admin PIN"
    override val setLocalAdminPinSubtitle = "This PIN protects your Cashier Join QR and Clone Admin QR on this phone (4–8 digits)."
    override val createStoreAction = "Create Store"
    override val cloneAdminSetPinTitle = "Clone Admin — Set Local PIN"
    override val cloneAdminSetPinSubtitle = "All cloned Admins have equal privileges. Set a local PIN (4–8 digits) to protect Admin QRs on this phone."
    override val activateAdminAction = "Activate Admin"
    override val enterAdminPin = "Enter Admin PIN"
    override val confirmAdminPin = "Confirm Admin PIN"
    override val cashierJoinQr = "Cashier Join QR"
    override val cloneAdminQr = "Clone Admin QR"
    override val scanOnCashierRegister = "Scan on Cashier Register"
    override val scanOn2ndAdminPhone = "Scan on 2nd Admin Phone"
    override val copyBackupKey = "Copy Backup Key"
    override val backupKeyCopied = "Backup Key Copied"
    override val leaveCurrentRoomTitle = "Leave Current Room?"
    override val leaveCurrentRoomBody = "This disconnects from the room/store and clears room credentials from this device. Your catalog items, categories, keywords, and scan stats will NOT be deleted."
    override val leaveAction = "Leave"
    override val copyAction = "Copy"
    override val copiedAction = "Copied"
    override val localPinDigitsLabel = "Local PIN (4–8 digits)"
    override val confirmPinLabel = "Confirm PIN"
    override val localAdminPinLabel = "Local Admin PIN"
    override val incorrectPin = "Incorrect PIN"
    override val unlockAction = "Unlock"
    override val changeLocalAdminPinTitle = "Change Local Admin PIN"
    override val currentPinLabel = "Current PIN"
    override val newPinDigitsLabel = "New PIN (4–8 digits)"
    override val noRegistersJoinedYet = "No registers have joined yet."
    override val adminBadge = "ADMIN"
    override val bannedBadge = "BANNED"
    override val onlineNow = "Online now"
    override val banAction = "Ban"
    override val unbanAction = "Unban"
    override val unifiedMeshSync = "Unified Mesh Sync"
    override val syncTransmissionSummary = "Sync Transmission Summary"
    override val turnOnAction = "Turn On"
    override val peersLabel = "Peers"
    override val targetDevice = "Target Device:"
    override val allConnectedPeers = "All Connected Peers"
    override val selectDataAttributesToSync = "Select Data Attributes to Sync"
    override val attrNames = "Names"
    override val attrItemPhotos = "Item Photos"
    override val attrPrices = "Prices"
    override val overwriteLabel = "Overwrite"
    override val transmissionStatus = "Transmission Status"
    override val totalItemsSent = "Total Items Sent"
    override val selectedAttributesTransmitted = "Selected Attributes Transmitted"
    override val forceOverwriteFlagsApplied = "Force Overwrite Flags Applied"
    override val perDeviceStatus = "Per-Device Status"
    override val syncAll = "Sync All"
    override val syncPeer = "Sync Peer"
    override val cancelSync = "Cancel Sync"
    override val newBadge = "NEW"
    override val diffBadge = "DIFF"
    override val localBadge = "LOCAL"
    override val incomingBadge = "INCOMING"
    override val itemPhoto = "Item Photo"
    override val forceBadge = "FORCE"
    override val hasPhoto = "Has Photo"
    override val noPhoto = "No Photo"
    override val newPhoto = "New Photo"
    override val declineAction = "Decline"
    override val applyingEllipsis = "Applying..."
    override val forceOverwriteTag = "FORCE OVERWRITE"
    override val softSuggestionTag = "SOFT SUGGESTION"
    override val visualMatchColorVariant = "Color/Flavor Variant"
    override val retakePhoto = "Retake"
    override val analyzingImage = "Analyzing image..."
    override val noVisualMatchesTitle = "No close matches found"
    override val noCatalogPhotosHint = "No product photos saved yet. Add photos to items to use Image Search."
    override val cameraNotReadyError = "Camera is still warming up. Please try again."
    override val visualAllCategoriesHint = "All categories"
    override val showMoreMatches = "Show more matches"
    override val tapToRecropHint = "Tap photo to re-crop"
}

object ArabicStrings : AppStrings {
    override val appName = "Cashier POS"
    override val beam = "بيم"
    override val nearbyMesh = "الاتصال القريب"
    override val meshRoom = "غرفة الاتصال"
    override val unifiedSync = "مزامنة"
    override val scan = "مسح"
    override val create = "إنشاء"
    override val catalog = "قائمة المواد"
    override val imageSearch = "بحث بالصورة"
    override val quickEdit = "تعديل سريع"
    override val pullDownLock = "قفل البطاقة"
    override val hiddenItems = "المواد المخفية"
    override val hiddenNumbers = "الأرقام المخفية"
    override val smartSearch = "البحث الذكي"
    override val typoTolerance = "تصحيح الأخطاء الإملائية"
    override val adminMaintenance = "صيانة البيانات"
    override val appearance = "المظهر"
    override val analytics = "الإحصائيات"
    override val admin = "مدير"
    override val cloneAdmin = "مدير إضافي"
    override val cashier = "كاشير"
    override val peer = "جهاز آخر"
    override val register = "جهاز كاشير"
    override val fallbackCode = "رمز بديل"
    override val keywords = "مرادفات البحث"
    override val backup = "نسخ احتياطي"
    override val restore = "استعادة"
    override val cancel = "إلغاء"
    override val close = "إغلاق"
    override val back = "رجوع"
    override val delete = "حذف"
    override val save = "حفظ"
    override val edit = "تعديل"
    override val confirm = "تأكيد"
    override val ok = "حسناً"
    override val done = "تم"
    override val apply = "تطبيق"
    override val remove = "إزالة"
    override val selected = "محدد"
    override val category = "القسم"
    override val categories = "الأقسام"
    override val settings = "الإعدادات"
    override val languageSectionTitle = "Language / اللغة"
    override val languageRowLabel = "Language / اللغة"
    override val languageEnglishLabel = "English"
    override val languageArabicLabel = "العربية"
    override val languageConfirmSwitchToArabicTitle = "التبديل إلى العربية؟"
    override val languageConfirmSwitchToArabicBody = "هل تريد تغيير لغة التطبيق إلى العربية؟"
    override val languageConfirmSwitchToArabicAction = "تبديل"
    override val languageConfirmSwitchToEnglishTitle = "Switch to English?"
    override val languageConfirmSwitchToEnglishBody = "Change the app language to English?"
    override val languageConfirmSwitchToEnglishAction = "Switch"
    override val languageConfirmCancel = "إلغاء"
    override val searchHint = "ابحث بالاسم أو الباركود…"
    override val searchShortHint = "بحث…"
    override val clearSearchDesc = "مسح البحث"
    override val allCategory = "الكل"
    override val itemsLabel = "المواد"
    override val loadMoreLabel = "تحميل المزيد (${isolateLtr("+50")})"
    override val categoryPrefix = "القسم:"
    override val tapToBrowseCategory = "اضغط لتصفح القسم"
    override val noMatchesInCategory = "لا توجد نتائج في"
    override val otherCategories = "أقسام أخرى"
    override val navMore = "المزيد"
    override val emptyCatalogTitle = "لا توجد مواد"
    override val showAll = "عرض الكل"
    override val createItem = "إضافة مادة"
    override val editItem = "تعديل المادة"
    override val sortPrefix = "الترتيب:"
    override val sortMostUsed = "الأكثر استخداماً"
    override val sortNewest = "الأحدث"
    override val sortOldest = "الأقدم"
    override val sortName = "الاسم"
    override val toggleSortOptionsDesc = "تبديل خيارات الترتيب"
    override val manageCategories = "إدارة الأقسام"
    override val deleteDuplicateBarcodes = "حذف الباركودات المكررة"
    override val updateDownloadingPrefix = "جاري تحميل"
    override val updateFailed = "تعذر تحميل التحديث"
    override val updateReadyTapToInstall = "جاهز — اضغط للتثبيت"
    override val updateAvailableTapToDownload = "متوفر — اضغط للتحميل"
    override val itemNoteTitle = "ملاحظة المادة"
    override val viewNote = "عرض الملاحظة"
    override val deleteItemTitle = "حذف المادة؟"
    override val confidential = "سري"
    override val locked = "مقفل"
    override val holdXToClose = "اضغط مطوّلاً على X للإغلاق"
    override val noteCopied = "تم نسخ الملاحظة"
    override val nameCopied = "تم نسخ الاسم"
    override val priceCopied = "تم نسخ السعر"
    override val barcodeCopied = "تم نسخ الباركود"
    override val itemName = "اسم المادة"
    override val barcodeNumber = "رقم الباركود"
    override val price = "السعر"
    override val pricePlaceholder = "مثال: 2500"
    override val notes = "ملاحظات"
    override val notesPlaceholder = "أضف ملاحظة لهذه المادة…"
    override val selectCategory = "اختر القسم"
    override val chooseCategoryDesc = "اختيار القسم"
    override val createNew = "إنشاء جديد"
    override val uploadImage = "رفع صورة"
    override val camera = "كاميرا"
    override val removeImage = "إزالة الصورة"
    override val removeImageTitle = "إزالة الصورة؟"
    override val removeImageBody = "هل أنت متأكد من إزالة الصورة المحددة من هذه المادة؟"
    override val restrictSync = "تقييد المزامنة"
    override val cropAndRotateImage = "قص وتدوير الصورة"
    override val rotate90 = "تدوير 90°"
    override val resetCrop = "إعادة القص"
    override val tightCrop = "قص"
    override val cropZoom = "تكبير القص"
    override val noBarcodeInImage = "لم يتم العثور على باركود في الصورة المحددة"
    override val couldNotLoadImage = "تعذر تحميل الصورة المحددة"
    override val enterItemNameError = "أدخل اسم المادة"
    override val enterOrScanBarcodeError = "أدخل رقم الباركود أو امسحه"
    override val scanBarcodeWithCameraDesc = "مسح الباركود بالكاميرا"
    override val scanBarcodeFromSavedImageDesc = "مسح الباركود من صورة محفوظة"
    override val productImageDesc = "صورة المادة (اضغط للقص أو التدوير)"
    override val cropOrRotateImageDesc = "قص أو تدوير الصورة"
    override val editedImagePreviewDesc = "معاينة الصورة المعدّلة"
    override val scanQrCode = "مسح رمز QR"
    override val scanBarcode = "مسح الباركود"
    override val allowCamera = "السماح بالكاميرا"
    override val scannerPausedTitle = "تم إيقاف الماسح مؤقتاً (توفير البطارية)"
    override val scannerPausedBody = "تم إيقاف الكاميرا مؤقتاً بعد 60 ثانية من عدم الاستخدام لتوفير البطارية."
    override val resumeScanner = "استئناف المسح"
    override val verifyingPrefix = "جاري التحقق:"
    override val scanFromSavedImage = "المسح من صورة محفوظة"
    override val qrOrRoomCode = "رمز QR / الغرفة"
    override val couldNotDetectBarcodeInImage = "لم يتم اكتشاف باركود في هذه الصورة"
    override val turnOffFlashlightDesc = "إيقاف الفلاش"
    override val turnOnFlashlightDesc = "تشغيل الفلاش"
    override val capture = "التقاط"
    override val savedImage = "صورة محفوظة"
    override val noDuplicateBarcodesBody = "لا توجد باركودات مكررة في قائمة المواد."
    override val viewDuplicates = "عرض المكررات"
    override val hideDuplicates = "إخفاء المكررات"
    override val categoryName = "اسم القسم"
    override val createCategory = "إنشاء قسم"
    override val editCategory = "تعديل القسم"
    override val categoryIcon = "أيقونة القسم"
    override val saveChanges = "حفظ التغييرات"
    override val deleteCategoryTitle = "حذف القسم؟"
    override val deleteSelectedItemsTitle = "حذف المواد المحددة؟"
    override val confirmCategoryAssignTitle = "تأكيد تعيين القسم؟"
    override val allNoSpecificCategory = "الكل (بدون قسم محدد)"
    override val newCategory = "قسم جديد"
    override val move = "نقل"
    override val importBackupBody = "هل تريد إضافة هذه الباركودات إلى قائمة المواد الحالية أم استبدال المواد الحالية بالكامل؟"
    override val overrideAction = "استبدال الكل"
    override val addToExistingAction = "إضافة إلى الحالي"
    override val deleteAndOverrideTitle = "حذف المواد الحالية والاستبدال؟"
    override val deleteAndOverrideAction = "حذف واستبدال"
    override val importStatsOtherRegisterHint =
        "من جهاز كاشير آخر — اتركه متوقفاً لنسخ المواد فقط دون خلط الإحصائيات. يتم دائماً تخطي التكرارات."
    override val importStatsSameDeviceHint =
        "يستعيد سجل المسح وأكثر المواد استخداماً بأمان دون تكرارات."
    override val extraSettings = "إعدادات إضافية"
    override val hiddenBarcode = "الباركود المخفي"
    override val hiddenBarcodeNumber = "رقم الباركود المخفي"
    override val enterBarcodeNumberPlaceholder = "أدخل رقم الباركود…"
    override val statistics = "الإحصائيات"
    override val weekly = "أسبوعي"
    override val daily = "يومي"
    override val topItems = "الأكثر استخداماً"
    override val jumpToCurrentWeek = "الانتقال للأسبوع الحالي"
    override val dailyScansColumnGraph = "مخطط المسح اليومي"
    override val tapDayColumnHint = "اضغط على أي يوم لعرض التفاصيل"
    override val tapToPickDate = "اضغط لاختيار التاريخ"
    override val totalScans = "إجمالي المسح"
    override val scansRecorded = "عمليات المسح المسجلة"
    override val products = "المواد"
    override val uniqueScanned = "مواد مختلفة ممسوحة"
    override val noScanTelemetryForDate = "لا توجد بيانات مسح لهذا التاريخ"
    override val unnamedProduct = "مادة بدون اسم"
    override val itemMaintenance = "صيانة البيانات"
    override val deleteItemTab = "حذف مادة"
    override val editOverwriteTab = "تعديل / استبدال"
    override val targetBarcodeToDelete = "الباركود المطلوب حذفه"
    override val enterBarcodePlaceholder = "أدخل الباركود"
    override val alsoApplyOnThisRegister = "تطبيق أيضاً على جهاز الكاشير هذا"
    override val issueDeleteCall = "إرسال طلب حذف"
    override val currentBarcodeTargetItem = "الباركود الحالي (المادة المستهدفة)"
    override val selectFieldsToOverwrite = "اختر الحقول المطلوب تعديلها"
    override val fieldBarcode = "الباركود"
    override val fieldName = "الاسم"
    override val fieldNote = "الملاحظة"
    override val newBarcode = "الباركود الجديد"
    override val enterNewBarcodePlaceholder = "أدخل الباركود الجديد"
    override val newItemName = "اسم المادة الجديد"
    override val enterItemNamePlaceholder = "أدخل اسم المادة"
    override val typeOrPickCategoryPlaceholder = "اكتب أو اختر قسماً (اتركه فارغاً للمسح)"
    override val newPrice = "السعر الجديد"
    override val enterPriceBlankClears = "أدخل السعر (اتركه فارغاً للمسح)"
    override val newNote = "الملاحظة الجديدة"
    override val enterNoteBlankClears = "أدخل الملاحظة (اتركها فارغة للمسح)"
    override val issueEditCall = "إرسال طلب تعديل"
    override val activeCallsLabel = "الطلبات النشطة"
    override val clearResponded = "مسح المكتملة"
    override val noActiveCallsBody = "لا توجد طلبات صيانة نشطة حالياً. الطلبات المرسلة أعلاه ستظهر هنا وتتم مزامنتها مع الأجهزة الأخرى."
    override val dismissCall = "إلغاء الطلب"
    override val keepActive = "إبقاء نشطاً"
    override val dismissCallTitle = "إلغاء طلب الصيانة؟"
    override val targetLabel = "الهدف"
    override val oldLabel = "السابق"
    override val newLabel = "الجديد"
    override val receiversLabel = "المستلمون"
    override val noRegistersResponded = "لم يستجب أي جهاز كاشير بعد."
    override val appliedDoneLabel = "تم التطبيق"
    override val noneYet = "لا يوجد بعد"
    override val notFoundPendingLabel = "غير موجود / قيد الانتظار"
    override val noneLabel = "لا يوجد"
    override val notFoundLabel = "غير موجود"
    override val pendingLabel = "قيد الانتظار"
    override val catalogIsEmpty = "قائمة المواد فارغة"
    override val noMatchingItems = "لا توجد مواد مطابقة"
    override val untitledItem = "مادة بدون اسم"
    override val themeColor = "لون السمة"
    override val lightMode = "وضع العرض"
    override val lightLabel = "فاتح"
    override val darkLabel = "داكن"
    override val catalogSettings = "إعدادات قائمة المواد"
    override val itemNotes = "ملاحظات المواد"
    override val deviceAndHardware = "الجهاز والأدوات"
    override val registerName = "اسم جهاز الكاشير"
    override val meshRoomStore = "غرفة الاتصال / المتجر"
    override val meshStatus = "حالة الاتصال القريب"
    override val onlineLabel = "متصل"
    override val offlineLabel = "غير متصل"
    override val vibrations = "الاهتزاز"
    override val soundEffects = "المؤثرات الصوتية"
    override val guide = "الدليل"
    override val advancedSettings = "إعدادات متقدمة"
    override val checkForUpdates = "التحقق من التحديثات"
    override val exportAction = "تصدير"
    override val importAction = "استيراد"
    override val about = "حول التطبيق"
    override val developedBy = "تطوير \u2066Mohaimen0\u2069"
    override val scanAnalyticsAndStats = "إحصائيات المسح"
    override val searchTypoCharCount = "تصحيح الأخطاء الإملائية (عدد الأحرف)"
    override val exactMatchOption = "0 (تطابق تام)"
    override val showCategorySearchShortcuts = "عرض اختصارات الأقسام في البحث"
    override val beamAutoTurnOff = "إيقاف بيم التلقائي"
    override val neverLabel = "أبداً"
    override val neverStayOn = "أبداً (يبقى مفعّلاً)"
    override val smartPhotoLoading = "تحميل الصور الذكي"
    override val scanCountSchedule = "جدول حساب المسح"
    override val activeShiftWindow = "فترة الدوام النشطة"
    override val selectShiftStartTime = "اختر وقت بداية الدوام"
    override val selectShiftEndTime = "اختر وقت نهاية الدوام"
    override val recentlyDeleted = "المحذوفة مؤخراً"
    override val autoCheckUpdates = "التحقق التلقائي من التحديثات"
    override val noRecentlyDeletedItems = "لا توجد مواد محذوفة مؤخراً."
    override val selectAction = "تحديد"
    override val restoreAll = "استعادة الكل"
    override val deleteAll = "حذف الكل"
    override val noneSelection = "إلغاء التحديد"
    override val deletePermanentlyTitle = "حذف نهائي؟"
    override val newAction = "جديد"
    override val noKeywordGroupsYet = "لا توجد مجموعات مرادفات بعد. اربط الكلمات المتشابهة حتى يعثر عليها البحث بسهولة."
    override val newKeywordGroup = "مجموعة مرادفات جديدة"
    override val editKeywordGroup = "تعديل مجموعة المرادفات"
    override val deleteKeywordGroupTitle = "حذف مجموعة المرادفات؟"
    override val deleteKeywordGroupsTitle = "حذف مجموعات المرادفات؟"
    override val searchKeywordsPlaceholder = "ابحث في مرادفات البحث…"
    override val updateAction = "تحديث"
    override val addAction = "إضافة"
    override val tapWordToEditHint = "اضغط على أي كلمة لتعديلها في المربع أعلاه."
    override val addAtLeastOneWordHint = "أضف كلمة واحدة على الأقل لحفظ المجموعة."
    override val alsoInAnotherGroupPrefix = "موجودة أيضاً في مجموعة أخرى:"
    override val offlineP2pMesh = "الاتصال القريب"
    override val p2pClusterActive = "الشبكة القريبة نشطة"
    override val meshDisabledHint = "الاتصال القريب متوقف (فعّله من الإعدادات أو بالضغط المطوّل على الأيقونة)"
    override val discoveredRegisters = "أجهزة الكاشير المكتشفة"
    override val liveLabel = "مباشر"
    override val offlineBeamTurnedOff = "بيم متوقف حالياً."
    override val turnOnOfflineBeam = "تشغيل بيم"
    override val searchingNearbyRegisters = "جاري البحث عن أجهزة قريبة…\nتأكد من تفعيل الاتصال القريب في الأجهزة الأخرى."
    override val selectAll = "تحديد الكل"
    override val clearAction = "مسح"
    override val quickBeam = "بيم سريع"
    override val textOrMessage = "نص / رسالة"
    override val viewOnly = "عرض فقط"
    override val beamTray = "صينية بيم"
    override val showAction = "عرض"
    override val renameRegisterHint = "أدخل اسماً يميّز جهاز الكاشير هذا في الشبكة (من 3 إلى 12 حرفاً، مثال: كاشير 1)."
    override val deviceNameLabel = "اسم الجهاز"
    override val beamBarcode = "إرسال باركود بـ بيم"
    override val meshTurnedOff = "الاتصال القريب متوقف حالياً."
    override val turnOnMesh = "تشغيل الاتصال القريب"
    override val noRegistersConnected = "لا توجد أجهزة كاشير متصلة للإرسال حالياً."
    override val bringAnotherDeviceHint = "قرّب جهازاً آخر يعمل بتطبيق Cashier POS مع تفعيل الاتصال القريب."
    override val selectDestinationRegister = "اختر جهاز الكاشير المستلم:"
    override val broadcastToAll = "إرسال للجميع"
    override val peerRegister = "جهاز كاشير"
    override val viewOnlyBanner = "بيم للعرض فقط • الحفظ ولقطات الشاشة معطّلة"
    override val alreadyInCatalog = "موجود في قائمة المواد"
    override val allInCatalog = "الكل في قائمة المواد"
    override val saveToCatalog = "حفظ في قائمة المواد"
    override val receivedHistory = "سجل البيم المستلم"
    override val noReceivedBeamsYet = "لا توجد رسائل بيم مستلمة بعد"
    override val receivedBeamsEmptyHint = "ستُحفظ هنا تلقائياً الباركودات والملاحظات المستلمة من الأجهزة الأخرى."
    override val backToMesh = "رجوع للاتصال القريب"
    override val roomSetupIntro = "اختر طريقة اتصال جهاز الكاشير هذا مع الأجهزة القريبة بدون إنترنت. فقط الأجهزة التي تشارك نفس رمز الغرفة تكتشف بعضها."
    override val registerNameCharsLabel = "اسم جهاز الكاشير (3–12 حرفاً)"
    override val scanQrToJoin = "مسح QR للانضمام لغرفة / متجر"
    override val type12CharCode = "أو اكتب الرمز من 12 خانة"
    override val roomStoreCodeLabel = "رمز الغرفة / المتجر"
    override val joinWithCode = "انضمام بالرمز"
    override val createPeerRoom = "إنشاء غرفة اتصال (بدون مدير)"
    override val createManagedStore = "إنشاء متجر مُدار (مدير)"
    override val pasteAdminBackupKey = "لصق مفتاح النسخ الاحتياطي للمدير"
    override val adminClonePayload = "بيانات المدير الإضافي"
    override val continueToSetPin = "متابعة لتعيين رمز PIN محلي"
    override val peerRoomQrCode = "رمز QR لغرفة الاتصال"
    override val scanFromAnotherRegister = "امسحه من جهاز كاشير آخر للانضمام"
    override val roomCodeLabel = "رمز الغرفة"
    override val leaveRoom = "مغادرة الغرفة"
    override val leaveStore = "مغادرة المتجر"
    override val cashierSecurityNotice = "تُقبل أوامر صيانة البيانات وقيود العرض فقط عندما تكون موقّعة من مدير المتجر."
    override val storeRegisters = "أجهزة المتجر"
    override val cashierJoinQrBtn = "رمز انضمام الكاشير"
    override val cloneAdminQrBtn = "إضافة مدير آخر / نسخة احتياطية"
    override val rotateStoreCode = "تغيير رمز المتجر"
    override val rotateStoreCodeHint = "ينشئ رمز اكتشاف جديد ويرسله للأجهزة المتصلة حالياً. يتطلب ضغطتين مع مؤقت أمان لـ 3 ثوانٍ."
    override val changePin = "تغيير رمز الحماية"
    override val setLocalAdminPinTitle = "تعيين رمز PIN محلي للمدير"
    override val setLocalAdminPinSubtitle = "يحمي هذا الرمز رموز QR لانضمام الكاشير والمدير الإضافي على هذا الهاتف (4–8 أرقام)."
    override val createStoreAction = "إنشاء المتجر"
    override val cloneAdminSetPinTitle = "مدير إضافي — تعيين رمز PIN محلي"
    override val cloneAdminSetPinSubtitle = "جميع المدراء الإضافيين لديهم صلاحيات متساوية. عيّن رمز PIN محلياً (4–8 أرقام) لحماية رموز المدير على هذا الهاتف."
    override val activateAdminAction = "تفعيل المدير"
    override val enterAdminPin = "أدخل رمز PIN للمدير"
    override val confirmAdminPin = "تأكيد رمز PIN للمدير"
    override val cashierJoinQr = "رمز انضمام الكاشير"
    override val cloneAdminQr = "رمز إضافة مدير آخر"
    override val scanOnCashierRegister = "امسحه على جهاز الكاشير"
    override val scanOn2ndAdminPhone = "امسحه على هاتف المدير الإضافي"
    override val copyBackupKey = "نسخ مفتاح النسخ الاحتياطي"
    override val backupKeyCopied = "تم نسخ مفتاح النسخ الاحتياطي"
    override val leaveCurrentRoomTitle = "مغادرة الغرفة الحالية؟"
    override val leaveCurrentRoomBody = "سيؤدي هذا إلى قطع الاتصال بالغرفة/المتجر ومسح بيانات الغرفة من هذا الجهاز. لن يتم حذف مواد قائمة المواد أو الأقسام أو مرادفات البحث أو الإحصائيات."
    override val leaveAction = "مغادرة"
    override val copyAction = "نسخ"
    override val copiedAction = "تم النسخ"
    override val localPinDigitsLabel = "رمز PIN المحلي (4–8 أرقام)"
    override val confirmPinLabel = "تأكيد رمز PIN"
    override val localAdminPinLabel = "رمز PIN المحلي للمدير"
    override val incorrectPin = "رمز PIN غير صحيح"
    override val unlockAction = "فتح"
    override val changeLocalAdminPinTitle = "تغيير رمز PIN المحلي للمدير"
    override val currentPinLabel = "رمز PIN الحالي"
    override val newPinDigitsLabel = "رمز PIN الجديد (4–8 أرقام)"
    override val noRegistersJoinedYet = "لم ينضم أي جهاز كاشير بعد."
    override val adminBadge = "مدير"
    override val bannedBadge = "محظور"
    override val onlineNow = "متصل الآن"
    override val banAction = "حظر"
    override val unbanAction = "إلغاء الحظر"
    override val unifiedMeshSync = "مزامنة الاتصال القريب"
    override val syncTransmissionSummary = "ملخص إرسال المزامنة"
    override val turnOnAction = "تشغيل"
    override val peersLabel = "الأجهزة"
    override val targetDevice = "الجهاز المستهدف:"
    override val allConnectedPeers = "جميع الأجهزة المتصلة"
    override val selectDataAttributesToSync = "اختر البيانات المطلوب مزامنتها"
    override val attrNames = "الأسماء"
    override val attrItemPhotos = "صور المواد"
    override val attrPrices = "الأسعار"
    override val overwriteLabel = "استبدال"
    override val transmissionStatus = "حالة الإرسال"
    override val totalItemsSent = "إجمالي المواد المرسلة"
    override val selectedAttributesTransmitted = "البيانات المرسلة"
    override val forceOverwriteFlagsApplied = "حقول الاستبدال الإلزامي"
    override val perDeviceStatus = "حالة كل جهاز"
    override val syncAll = "مزامنة الكل"
    override val syncPeer = "مزامنة الجهاز"
    override val cancelSync = "إلغاء المزامنة"
    override val newBadge = "جديد"
    override val diffBadge = "تعديل"
    override val localBadge = "محلي"
    override val incomingBadge = "وارد"
    override val itemPhoto = "صورة المادة"
    override val forceBadge = "إلزامي"
    override val hasPhoto = "توجد صورة"
    override val noPhoto = "بدون صورة"
    override val newPhoto = "صورة جديدة"
    override val declineAction = "رفض"
    override val applyingEllipsis = "جاري التطبيق…"
    override val forceOverwriteTag = "استبدال إلزامي"
    override val softSuggestionTag = "اقتراح مرن"
    override val visualMatchColorVariant = "لون/نكهة أخرى"
    override val retakePhoto = "إعادة التصوير"
    override val analyzingImage = "جاري تحليل الصورة…"
    override val noVisualMatchesTitle = "لم يتم العثور على نتائج قريبة"
    override val noCatalogPhotosHint = "لا توجد صور منتجات محفوظة بعد. أضف صوراً للمواد لاستخدام البحث بالصورة."
    override val cameraNotReadyError = "الكاميرا قيد التشغيل، حاول مرة أخرى."
    override val visualAllCategoriesHint = "كل الأقسام"
    override val showMoreMatches = "عرض المزيد من النتائج"
    override val tapToRecropHint = "انقر على الصورة لإعادة القص"
}

fun formatItemsCount(isArabic: Boolean, count: Int): String =
    if (isArabic) {
        val n = isolateLtr(count.toString())
        arabicPlural(
            count = count,
            zero = "0 مواد",
            one = "مادة واحدة",
            two = "مادتان",
            few = "$n مواد",
            many = "$n مادة",
            other = "$n مادة"
        )
    } else {
        "$count item(s)"
    }

fun formatDuplicateBarcodesCountBody(isArabic: Boolean, count: Int): String =
    if (isArabic) {
        val n = isolateLtr(count.toString())
        arabicPlural(
            count = count,
            zero = "لا توجد باركودات مكررة في قائمة المواد.",
            one = "يوجد باركود مكرر واحد في قائمة المواد.",
            two = "يوجد باركودان مكرران في قائمة المواد.",
            few = "توجد $n باركودات مكررة في قائمة المواد.",
            many = "يوجد $n باركوداً مكرراً في قائمة المواد.",
            other = "يوجد $n باركود مكرر في قائمة المواد."
        )
    } else {
        if (count == 0) {
            "There are 0 duplicate barcodes in your catalog."
        } else {
            "There are $count duplicate barcode(s) in your catalog."
        }
    }

fun formatProgressOf(isArabic: Boolean, current: Int, total: Int): String =
    if (isArabic) {
        "${isolateLtr(current.toString())} من ${isolateLtr(total.toString())}"
    } else {
        "$current of $total"
    }

fun formatDeleteItemConfirm(isArabic: Boolean, name: String, barcode: String): String =
    if (isArabic) {
        "هل أنت متأكد من حذف \"$name\" (${isolateLtr(barcode)})؟"
    } else {
        "Are you sure you want to delete \"$name\" ($barcode)?"
    }

fun formatDeleteCategoryConfirm(isArabic: Boolean, name: String): String =
    if (isArabic) {
        "هل أنت متأكد من حذف القسم \"$name\"؟"
    } else {
        "Are you sure you want to delete the category \"$name\"?"
    }

fun formatDeleteSelectedItemsConfirm(isArabic: Boolean, count: Int): String =
    if (isArabic) {
        "هل أنت متأكد من حذف ${formatItemsCount(true, count)} المحددة؟"
    } else {
        "Are you sure you want to delete $count selected item(s)?"
    }

fun formatConfirmCategoryAssignBody(isArabic: Boolean, count: Int, displayCategory: String): String =
    if (isArabic) {
        "هل أنت متأكد من إضافة ${formatItemsCount(true, count)} المحددة إلى $displayCategory؟"
    } else {
        "Are you sure you want to add $count selected item(s) to $displayCategory?"
    }

fun formatMoveItemsToCategoryTitle(isArabic: Boolean, count: Int): String =
    if (isArabic) {
        "نقل ${formatItemsCount(true, count)} إلى قسم"
    } else {
        "Move $count Item(s) to Category"
    }

fun formatImportBackupTitle(isArabic: Boolean, count: Int): String =
    if (isArabic) {
        "استيراد نسخة احتياطية (${formatItemsCount(true, count)})"
    } else {
        "Import Backup ($count Items)"
    }

fun formatIncludeScanStatsLabel(isArabic: Boolean, count: Int): String =
    if (isArabic) {
        "تضمين إحصائيات المسح (${isolateLtr(count.toString())})"
    } else {
        "Include Scan Statistics ($count)"
    }

fun formatDeleteAndOverrideBody(
    isArabic: Boolean,
    importedCount: Int,
    includeStatistics: Boolean,
    scanEventsCount: Int
): String =
    if (isArabic) {
        val statsNote = if (includeStatistics && scanEventsCount > 0) {
            " سيتم أيضاً استبدال إحصائيات المسح الحالية بـ ${isolateLtr(scanEventsCount.toString())} عملية مسح من النسخة الاحتياطية."
        } else {
            " ستبقى إحصائيات المسح الحالية دون تغيير."
        }
        "سيؤدي الاستبدال إلى حذف جميع المواد والأقسام المحفوظة حالياً نهائياً قبل استيراد ${formatItemsCount(true, importedCount)}.$statsNote هل أنت متأكد؟"
    } else {
        val statsNote = if (includeStatistics && scanEventsCount > 0) {
            " Existing scan statistics will also be replaced with $scanEventsCount backup event(s)."
        } else {
            " Your existing scan statistics will be kept untouched."
        }
        "Overriding will permanently delete all currently saved items and categories before importing $importedCount item(s).$statsNote Are you sure?"
    }

val LocalAppStrings = staticCompositionLocalOf<AppStrings> { EnglishStrings }

// Phase 3 plural & formatting helpers
fun formatTotalWeekScans(isArabic: Boolean, count: Int): String =
    if (isArabic) {
        "إجمالي المسح هذا الأسبوع: ${isolateLtr(count.toString())}"
    } else {
        "$count total scans this week"
    }

fun formatScansCount(isArabic: Boolean, count: Int): String =
    if (isArabic) {
        val n = isolateLtr(count.toString())
        arabicPlural(
            count = count,
            zero = "0 مسح",
            one = "مسحة واحدة",
            two = "مسحتان",
            few = "$n مسحات",
            many = "$n مسحة",
            other = "$n مسحة"
        )
    } else {
        "$count scans"
    }

fun formatScannedProductsOnDate(isArabic: Boolean, date: String, count: Int): String =
    if (isArabic) {
        "المواد الممسوحة في ${isolateLtr(date)} (${isolateLtr(count.toString())})"
    } else {
        "Scanned Products on $date ($count)"
    }

fun formatMostScannedProducts(isArabic: Boolean, count: Int): String =
    if (isArabic) {
        "الأكثر استخداماً (${isolateLtr(count.toString())})"
    } else {
        "Most Scanned Products ($count)"
    }

fun formatShowMoreCount(isArabic: Boolean, count: Int): String =
    if (isArabic) {
        "عرض المزيد (+${isolateLtr(count.toString())})"
    } else {
        "Show More ($count more)"
    }

fun formatDismissCallBody(isArabic: Boolean, barcode: String): String =
    if (isArabic) {
        "سيوقف هذا بث طلب الصيانة (${isolateLtr(barcode)}) للأجهزة الأخرى. لن يلغي التغييرات التي تم تطبيقها بالفعل."
    } else {
        "This stops broadcasting the maintenance call ($barcode) to other registers. It does not undo changes already applied."
    }

fun formatItemsFoundCount(isArabic: Boolean, count: Int): String =
    if (isArabic) {
        "تم العثور على ${formatItemsCount(true, count)}"
    } else {
        "$count item(s) found"
    }

fun formatTypoCharsCount(isArabic: Boolean, count: Int): String =
    if (isArabic) {
        val n = isolateLtr(count.toString())
        arabicPlural(
            count = count,
            zero = "0 (تطابق تام)",
            one = "حرف واحد",
            two = "حرفان",
            few = "$n أحرف",
            many = "$n حرفاً",
            other = "$n حرف"
        )
    } else {
        if (count == 0) "0 (Exact match)" else "$count char(s)"
    }

fun formatGroupsCount(isArabic: Boolean, count: Int): String =
    if (isArabic) {
        val n = isolateLtr(count.toString())
        arabicPlural(
            count = count,
            zero = "0 مجموعات",
            one = "مجموعة واحدة",
            two = "مجموعتان",
            few = "$n مجموعات",
            many = "$n مجموعة",
            other = "$n مجموعة"
        )
    } else {
        "$count group(s)"
    }

fun formatMinutesShort(isArabic: Boolean, minutes: Int): String =
    if (minutes == 0) {
        if (isArabic) "أبداً" else "Never"
    } else {
        if (isArabic) "${isolateLtr(minutes.toString())} د" else "${minutes}m"
    }

fun formatMinutesLong(isArabic: Boolean, minutes: Int): String =
    if (minutes == 0) {
        if (isArabic) "أبداً (يبقى مفعّلاً)" else "Never (Stay On)"
    } else {
        if (isArabic) {
            val n = isolateLtr(minutes.toString())
            arabicPlural(
                count = minutes,
                zero = "0 دقيقة",
                one = "دقيقة واحدة",
                two = "دقيقتان",
                few = "$n دقائق",
                many = "$n دقيقة",
                other = "$n دقيقة"
            )
        } else {
            "$minutes min"
        }
    }

fun formatCallsCount(isArabic: Boolean, count: Int): String =
    if (isArabic) {
        val n = isolateLtr(count.toString())
        arabicPlural(
            count = count,
            zero = "0 طلبات",
            one = "طلب واحد",
            two = "طلبان",
            few = "$n طلبات",
            many = "$n طلباً",
            other = "$n طلب"
        )
    } else {
        "$count call(s)"
    }

fun formatDeletePermanentlyBody(isArabic: Boolean, count: Int): String =
    if (isArabic) {
        "حذف ${formatItemsCount(true, count)} نهائياً؟ لا يمكن التراجع عن ذلك."
    } else {
        "Permanently delete $count item(s)? This cannot be undone."
    }

fun formatFoundInGroups(isArabic: Boolean, matched: Int, total: Int): String =
    if (isArabic) {
        "موجود في ${isolateLtr(matched.toString())} من ${formatGroupsCount(true, total)}"
    } else {
        "Found in $matched of $total group(s)"
    }

fun formatQueryNotFoundInGroups(isArabic: Boolean, query: String): String =
    if (isArabic) {
        "لم يتم العثور على \"$query\" في أي مجموعة."
    } else {
        "\"$query\" was not found in any group."
    }

fun formatCreateGroupWithQuery(isArabic: Boolean, query: String): String =
    if (isArabic) {
        "إنشاء مجموعة مع \"$query\""
    } else {
        "Create group with \"$query\""
    }

fun formatDeleteKeywordGroupsBody(isArabic: Boolean, count: Int): String =
    if (isArabic) {
        "حذف ${formatGroupsCount(true, count)} المحددة نهائياً؟ لا يمكن التراجع عن ذلك."
    } else {
        "Permanently delete $count selected keyword group(s)? This cannot be undone."
    }

fun formatDeleteSingleKeywordGroupBody(isArabic: Boolean, words: List<String>): String =
    if (isArabic) {
        "هل أنت متأكد من حذف مجموعة المرادفات هذه (${words.joinToString("، ")})؟"
    } else {
        "Are you sure you want to delete this keyword group (${words.joinToString(", ")})?"
    }

// Phase 4 formatting helpers
fun formatSelectedOfTotal(isArabic: Boolean, selected: Int, total: Int): String =
    if (isArabic) {
        "تم تحديد ${isolateLtr(selected.toString())} من ${isolateLtr(total.toString())}"
    } else {
        "$selected of $total selected"
    }

fun formatSwipeThroughRegisters(isArabic: Boolean, count: Int): String =
    if (isArabic) {
        "اسحب للتنقل بين الأجهزة (${isolateLtr(count.toString())})"
    } else {
        "Swipe to scroll through all $count registers"
    }

fun formatSendToPeer(isArabic: Boolean, peerName: String): String =
    if (isArabic) {
        "إرسال إلى $peerName"
    } else {
        "Send to $peerName"
    }

fun formatFromSender(isArabic: Boolean, sender: String): String =
    if (isArabic) {
        "من: $sender"
    } else {
        "From: $sender"
    }

fun formatSaveNewCount(isArabic: Boolean, count: Int): String =
    if (isArabic) {
        "حفظ الجديد (${isolateLtr(count.toString())})"
    } else {
        "Save New ($count)"
    }

fun formatLastSeen(isArabic: Boolean, time: String): String =
    if (isArabic) {
        "آخر ظهور ${isolateLtr(time)}"
    } else {
        "Last seen $time"
    }

fun formatSyncCatalogSummary(
    isArabic: Boolean,
    items: Int,
    categories: Int,
    keywordGroups: Int
): String =
    if (isArabic) {
        val catsText = arabicPlural(
            count = categories,
            zero = "0 أقسام",
            one = "قسم واحد",
            two = "قسمان",
            few = "${isolateLtr(categories.toString())} أقسام",
            many = "${isolateLtr(categories.toString())} قسماً",
            other = "${isolateLtr(categories.toString())} قسم"
        )
        "${formatItemsCount(true, items)} • $catsText • ${formatGroupsCount(true, keywordGroups)}"
    } else {
        "$items items • $categories categories • $keywordGroups keyword groups"
    }

fun formatSentItemsBreakdown(
    isArabic: Boolean,
    total: Int,
    newCount: Int,
    updatedCount: Int
): String =
    if (isArabic) {
        "${isolateLtr(total.toString())} (${isolateLtr(newCount.toString())} جديد، ${isolateLtr(updatedCount.toString())} محدّث)"
    } else {
        "$total ($newCount new, $updatedCount updated)"
    }

fun formatIncomingSyncFrom(isArabic: Boolean, sender: String): String =
    if (isArabic) {
        "مزامنة واردة من $sender"
    } else {
        "Incoming Sync from $sender"
    }

fun formatThemePresetLabel(isArabic: Boolean, preset: AppThemePreset): String =
    if (!isArabic) {
        preset.label
    } else {
        when (preset) {
            AppThemePreset.GRAPHITE -> "جرافيت دافئ"
            AppThemePreset.OLED -> "أسود نقي"
            AppThemePreset.PURPLE -> "بنفسجي هادئ"
            AppThemePreset.COBALT -> "أزرق ملكي"
            AppThemePreset.OCEAN -> "أزرق محيطي"
            AppThemePreset.EMERALD -> "أخضر زمردي"
            AppThemePreset.AMBER -> "كهرماني ذهبي"
            AppThemePreset.TERRACOTTA -> "طيني دافئ"
            AppThemePreset.ROSE -> "وردي هادئ"
            AppThemePreset.MADRID -> "الملكي الأبيض"
            AppThemePreset.BARCA -> "البلوغرانا"
            AppThemePreset.CYBERPUNK -> "نيون أركيد"
            AppThemePreset.RECEIPT -> "ورقة الفاتورة"
            AppThemePreset.RANDOM -> "عشوائي"
        }
    }

fun formatVisualMatchPercent(isArabic: Boolean, percent: Int): String {
    val p = percent.coerceIn(0, 100)
    return if (isArabic) {
        "تطابق ${isolateLtr("$p%")}"
    } else {
        "Visual $p%"
    }
}

fun formatVisualResultsBanner(
    isArabic: Boolean,
    count: Int
): String {
    return if (isArabic) {
        "بحث بالصورة • ${formatItemsCount(true, count)}"
    } else {
        "Image Search • $count found"
    }
}

fun formatVisualIndexingProgress(
    isArabic: Boolean,
    done: Int,
    total: Int
): String {
    return if (isArabic) {
        "جاري فهرسة الصور (${isolateLtr("$done/$total")})…"
    } else {
        "Indexing photos ($done/$total)..."
    }
}
