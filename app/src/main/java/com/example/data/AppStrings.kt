package com.example.data

import com.example.model.AppLanguage

/**
 * Centralized translation strings for all 12 supported ManaForm languages.
 * Extensible: adding a new language only requires adding an AppLanguage entry and a UiStrings block.
 */
data class UiStrings(
    // App & Navigation
    val navHome: String,
    val navExplore: String,
    val navAssistant: String,
    val navActivities: String,
    val navProfile: String,
    // Registration & Validation
    val regTitle: String,
    val regSubtitle: String,
    val labelFullName: String,
    val placeholderFullName: String,
    val labelPhone: String,
    val hintPhoneUnverified: String,
    val labelState: String,
    val placeholderState: String,
    val labelDistrict: String,
    val placeholderDistrict: String,
    val hintSelectStateFirst: String,
    val labelLanguage: String,
    val searchPlaceholder: String,
    val noMatchesFound: String,
    val btnContinue: String,
    val errNameRequired: String,
    val errPhoneInvalid: String,
    val errStateRequired: String,
    val errDistrictRequired: String,
    val errDistrictMismatch: String,
    val msgProfileSavedDevice: String,
    val msgProfileSavedCloud: String,
    val msgProfileUpdated: String,
    val msgSaving: String,
    val adminPortalLabel: String,
    // Dashboard
    val greetingPrefix: String,
    val loadingWeather: String,
    val weatherLabel: String,
    val humidityLabel: String,
    val rainLabel: String,
    val windLabel: String,
    val aiLeafScanBadge: String,
    val checkLeafHealth: String,
    val checkLeafDesc: String,
    val smartFarmTools: String,
    val toolIrrigation: String,
    val toolFertilizer: String,
    val toolCalendar: String,
    val toolProfit: String,
    val toolMarket: String,
    val toolShops: String,
    val askAiTitle: String,
    val askAiDesc: String,
    val recentScansTitle: String,
    val statusHealthy: String,
    val statusUncertain: String,
    val statusDetected: String,
    // Explore
    val exploreTitle: String,
    val exploreSubtitle: String,
    // Leaf Scan & Disease Results
    val scanTitle: String,
    val scanSubtitle: String,
    val resultLanguageLabel: String,
    val btnCamera: String,
    val btnGallery: String,
    val btnAnalyze: String,
    val analyzingText: String,
    val symptomsTitle: String,
    val causesTitle: String,
    val preventionTitle: String,
    val organicRemediesTitle: String,
    val chemicalGuidanceTitle: String,
    val recoveryStepsTitle: String,
    // Assistant
    val assistantTitle: String,
    val assistantSubtitle: String,
    val assistantEmptyTitle: String,
    val assistantEmptyDesc: String,
    val assistantInputPlaceholder: String,
    val thinkingText: String,
    val clearChatTitle: String,
    val clearChatDesc: String,
    val btnClear: String,
    val btnCancel: String,
    // Activities
    val activitiesTitle: String,
    val activitiesSubtitle: String,
    val tabScans: String,
    val tabReminders: String,
    val tabProfits: String,
    val btnClose: String,
    val btnDone: String,
    // Profile & Settings
    val profileTitle: String,
    val notificationsTitle: String,
    val notifyIrrigation: String,
    val notifyFertilizer: String,
    val notifyDiseaseAlerts: String,
    val notifyWeather: String,
    val notifyMarket: String,
    val btnSaveProfile: String,
    val profileBadgeFarmer: String,
    val recoveryNotice: String,
    val btnRetry: String,
    val genericError: String,
)

object AppStrings {

    fun forLanguage(language: AppLanguage): UiStrings = when (language) {
        AppLanguage.EN -> english
        AppLanguage.TE -> telugu
        AppLanguage.HI -> hindi
        AppLanguage.TA -> tamil
        AppLanguage.KN -> kannada
        AppLanguage.ML -> malayalam
        AppLanguage.MR -> marathi
        AppLanguage.BN -> bengali
        AppLanguage.GU -> gujarati
        AppLanguage.PA -> punjabi
        AppLanguage.OR -> odia
        AppLanguage.UR -> urdu
    }

    private val english = UiStrings(
        navHome = "Home", navExplore = "Explore", navAssistant = "AI Help", navActivities = "Activities", navProfile = "Profile",
        regTitle = "Farmer Registration", regSubtitle = "Enter your details to start using ManaForm in your language.",
        labelFullName = "Farmer Name", placeholderFullName = "Enter your full name",
        labelPhone = "Phone Number", hintPhoneUnverified = "Contact number only — no OTP verification required",
        labelState = "State / Union Territory", placeholderState = "Select your state",
        labelDistrict = "District", placeholderDistrict = "Select your district",
        hintSelectStateFirst = "Select a state first",
        labelLanguage = "Preferred Language", searchPlaceholder = "Search...", noMatchesFound = "No matches found",
        btnContinue = "Continue to ManaForm",
        errNameRequired = "Please enter your full name (at least 2 characters).",
        errPhoneInvalid = "Please enter a valid mobile number for the selected country code.",
        errStateRequired = "Please select your state.",
        errDistrictRequired = "Please select your district.",
        errDistrictMismatch = "Selected district does not belong to the chosen state.",
        msgProfileSavedDevice = "Profile saved on this device.",
        msgProfileSavedCloud = "Profile saved securely to ManaForm cloud.",
        msgProfileUpdated = "Profile updated.",
        msgSaving = "Saving...",
        adminPortalLabel = "Administrator Login",
        greetingPrefix = "Good day", loadingWeather = "Loading live weather...", weatherLabel = "Weather",
        humidityLabel = "Humidity", rainLabel = "Rain", windLabel = "Wind",
        aiLeafScanBadge = "AI LEAF SCAN", checkLeafHealth = "Check Crop Leaf Health",
        checkLeafDesc = "Snap a leaf photo for symptoms, organic remedies & care steps.",
        smartFarmTools = "Smart Farm Tools",
        toolIrrigation = "Irrigation", toolFertilizer = "Fertilizer", toolCalendar = "Calendar",
        toolProfit = "Profit", toolMarket = "Market", toolShops = "Shops",
        askAiTitle = "Ask ManaForm AI Assistant", askAiDesc = "Get crop guidance in your preferred language",
        recentScansTitle = "Recent Scans", statusHealthy = "Healthy", statusUncertain = "Uncertain", statusDetected = "Detected",
        exploreTitle = "Explore Tools", exploreSubtitle = "Smart crop monitoring, planning & local guidance",
        scanTitle = "AI Leaf Disease Scan", scanSubtitle = "Capture a clear single leaf in daylight",
        resultLanguageLabel = "Language:", btnCamera = "Camera", btnGallery = "Gallery",
        btnAnalyze = "Analyze Leaf Disease", analyzingText = "Analyzing Leaf...",
        symptomsTitle = "Symptoms", causesTitle = "Possible Causes", preventionTitle = "Prevention",
        organicRemediesTitle = "Organic Remedies", chemicalGuidanceTitle = "Chemical Guidance (Check Label & Local Expert)",
        recoveryStepsTitle = "Recovery & Next Steps",
        assistantTitle = "AI Assistant", assistantSubtitle = "Crop guidance in your language",
        assistantEmptyTitle = "How can I help your farm today?",
        assistantEmptyDesc = "Ask about crop care, plant diseases, organic remedies, irrigation timing, or harvest tips.",
        assistantInputPlaceholder = "Ask about crops...", thinkingText = "Thinking...",
        clearChatTitle = "Clear Conversation?", clearChatDesc = "This will remove your saved assistant messages.",
        btnClear = "Clear", btnCancel = "Cancel",
        activitiesTitle = "My Activities", activitiesSubtitle = "Saved scans, crop reminders & profit records",
        tabScans = "Scans", tabReminders = "Reminders", tabProfits = "Profits",
        btnClose = "Close", btnDone = "Done",
        profileTitle = "Farmer Profile", notificationsTitle = "Notification Preferences",
        notifyIrrigation = "Irrigation reminders", notifyFertilizer = "Fertilizer reminders",
        notifyDiseaseAlerts = "Regional disease alerts", notifyWeather = "Weather warnings", notifyMarket = "Market updates",
        btnSaveProfile = "Save Profile", profileBadgeFarmer = "Registered Farmer",
        recoveryNotice = "Your profile is stored locally on this device (and synced to ManaForm cloud when authenticated). Clearing app data or reinstalling will remove local data.",
        btnRetry = "Retry", genericError = "Something went wrong. Please try again."
    )

    private val telugu = english.copy(
        navHome = "హోమ్", navExplore = "సాధనాలు", navAssistant = "AI సహాయం", navActivities = "చరిత్ర", navProfile = "ప్రొఫైల్",
        regTitle = "రైతు నమోదు", regSubtitle = "మీ భాషలో ManaForm ఉపయోగించడానికి మీ వివరాలు నమోదు చేయండి.",
        labelFullName = "రైతు పేరు", placeholderFullName = "మీ పూర్తి పేరు నమోదు చేయండి",
        labelPhone = "ఫోన్ నంబర్", hintPhoneUnverified = "సంప్రదింపు నంబర్ మాత్రమే — OTP అవసరం లేదు",
        labelState = "రాష్ట్రం / కేంద్రపాలిత ప్రాంతం", placeholderState = "మీ రాష్ట్రం ఎంచుకోండి",
        labelDistrict = "జిల్లా", placeholderDistrict = "మీ జిల్లా ఎంచుకోండి",
        hintSelectStateFirst = "ముందుగా రాష్ట్రం ఎంచుకోండి",
        labelLanguage = "ఇష్టమైన భాష", searchPlaceholder = "వెతకండి...", noMatchesFound = "ఫలితాలు కనుగొనబడలేదు",
        btnContinue = "ManaForm కు కొనసాగండి",
        errNameRequired = "దయచేసి మీ పూర్తి పేరు నమోదు చేయండి.",
        errPhoneInvalid = "దయచేసి సరైన మొబైల్ నంబర్ నమోదు చేయండి.",
        errStateRequired = "దయచేసి మీ రాష్ట్రం ఎంచుకోండి.",
        errDistrictRequired = "దయచేసి మీ జిల్లా ఎంచుకోండి.",
        errDistrictMismatch = "ఎంచుకున్న జిల్లా ఆ రాష్ట్రానికి చెందినది కాదు.",
        msgProfileSavedDevice = "ప్రొఫైల్ ఈ పరికరంలో సేవ్ చేయబడింది.",
        msgProfileSavedCloud = "ప్రొఫైల్ ManaForm క్లౌడ్‌లో సేవ్ చేయబడింది.",
        msgProfileUpdated = "ప్రొఫైల్ అప్‌డేట్ చేయబడింది.",
        msgSaving = "సేవ్ అవుతోంది...",
        adminPortalLabel = "అడ్మిన్ లాగిన్",
        greetingPrefix = "నమస్కారం", loadingWeather = "వాతావరణం లోడ్ అవుతోంది...", weatherLabel = "వాతావరణం",
        humidityLabel = "తేమ", rainLabel = "వర్షం", windLabel = "గాలి",
        aiLeafScanBadge = "AI ఆకు స్కాన్", checkLeafHealth = "ఆకు వ్యాధి గుర్తింపు",
        checkLeafDesc = "ఫోటో తీసి లక్షణాలు, సేంద్రియ నివారణలు తెలుసుకోండి.",
        smartFarmTools = "పంట సాధనాలు",
        toolIrrigation = "నీటిపారుదల", toolFertilizer = "ఎరువులు", toolCalendar = "క్యాలెండర్",
        toolProfit = "లాభం", toolMarket = "మార్కెట్", toolShops = "షాపులు",
        askAiTitle = "AI వ్యవసాయ సహాయకుడు", askAiDesc = "మీ భాషలో తక్షణ పంట సలహా పొందండి",
        recentScansTitle = "ఇటీవలి పరీక్షలు", statusHealthy = "ఆరోగ్యం", statusUncertain = "అనిశ్చితం", statusDetected = "జాగ్రత్త",
        exploreTitle = "అన్వేషించండి", exploreSubtitle = "పంట పర్యవేక్షణ మరియు వ్యవసాయ ప్రణాళిక",
        scanTitle = "AI ఆకు వ్యాధి స్కానర్", scanSubtitle = "పగటి వెలుతురులో స్పష్టమైన ఫోటో తీయండి",
        resultLanguageLabel = "భాష:", btnCamera = "కెమెరా", btnGallery = "గ్యాలరీ",
        btnAnalyze = "వ్యాధిని విశ్లేషించండి", analyzingText = "విశ్లేషిస్తోంది...",
        symptomsTitle = "లక్షణాలు", causesTitle = "కారణాలు", preventionTitle = "నివారణ పద్ధతులు",
        organicRemediesTitle = "సేంద్రియ నివారణలు", chemicalGuidanceTitle = "రసాయన సూచనలు (లేబుల్ & నిపుణుల సలహా తప్పనిసరి)",
        recoveryStepsTitle = "తదుపరి చర్యలు",
        assistantTitle = "AI సహాయకుడు", assistantSubtitle = "మీ భాషలో పంట సలహాలు",
        assistantEmptyTitle = "ఈరోజు మీ పొలానికి ఎలా సహాయపడగలను?",
        assistantEmptyDesc = "పంట సాగు, వ్యాధులు, సేంద్రియ నివారణలు, నీటిపారుదల గురించి అడగండి.",
        assistantInputPlaceholder = "ప్రశ్న టైప్ చేయండి...", thinkingText = "ఆలోచిస్తోంది...",
        clearChatTitle = "సంభాషణ తొలగించాలా?", clearChatDesc = "మీ సేవ్ చేసిన సందేశాలు తొలగించబడతాయి.",
        btnClear = "తొలగించు", btnCancel = "రద్దు",
        activitiesTitle = "కార్యకలాపాలు", activitiesSubtitle = "స్కాన్లు, రిమైండర్లు మరియు లాభం లెక్కలు",
        tabScans = "స్కాన్‌లు", tabReminders = "రిమైండర్లు", tabProfits = "లాభం",
        btnClose = "మూసివేయి", btnDone = "సరే",
        profileTitle = "రైతు ప్రొఫైల్", notificationsTitle = "నోటిఫికేషన్ సెట్టింగ్స్",
        notifyIrrigation = "నీటిపారుదల రిమైండర్లు", notifyFertilizer = "ఎరువుల రిమైండర్లు",
        notifyDiseaseAlerts = "ప్రాంతీయ వ్యాధి హెచ్చరికలు", notifyWeather = "వాతావరణ హెచ్చరికలు", notifyMarket = "మార్కెట్ అప్‌డేట్‌లు",
        btnSaveProfile = "మార్పులను సేవ్ చేయండి", profileBadgeFarmer = "నమోదిత రైతు",
        recoveryNotice = "మీ ప్రొఫైల్ ఈ పరికరంలో సేవ్ చేయబడింది. యాప్ డేటా తొలగిస్తే లేదా రీఇన్‌స్టాల్ చేస్తే స్థానిక డేటా తొలగిపోతుంది.",
        btnRetry = "మళ్లీ ప్రయత్నించండి", genericError = "సమస్య ఏర్పడింది. మళ్లీ ప్రయత్నించండి."
    )

    private val hindi = english.copy(
        navHome = "होम", navExplore = "टूल्स", navAssistant = "AI मदद", navActivities = "गतिविधि", navProfile = "प्रोफ़ाइल",
        regTitle = "किसान पंजीकरण", regSubtitle = "अपनी भाषा में ManaForm शुरू करने के लिए विवरण भरें।",
        labelFullName = "किसान का नाम", placeholderFullName = "अपना पूरा नाम दर्ज करें",
        labelPhone = "फ़ोन नंबर", hintPhoneUnverified = "केवल संपर्क नंबर — OTP आवश्यक नहीं",
        labelState = "राज्य / केंद्र शासित प्रदेश", placeholderState = "अपना राज्य चुनें",
        labelDistrict = "जिला", placeholderDistrict = "अपना जिला चुनें", hintSelectStateFirst = "पहले राज्य चुनें",
        labelLanguage = "पसंदीदा भाषा", searchPlaceholder = "खोजें...", noMatchesFound = "कोई परिणाम नहीं मिला",
        btnContinue = "ManaForm में जारी रखें",
        errNameRequired = "कृपया अपना पूरा नाम दर्ज करें।", errPhoneInvalid = "कृपया सही मोबाइल नंबर दर्ज करें।",
        errStateRequired = "कृपया अपना राज्य चुनें।", errDistrictRequired = "कृपया अपना जिला चुनें।",
        msgProfileSavedDevice = "प्रोफ़ाइल इस डिवाइस पर सहेजा गया।", msgProfileUpdated = "प्रोफ़ाइल अपडेट हो गया।",
        greetingPrefix = "नमस्कार", loadingWeather = "मौसम लोड हो रहा है...", weatherLabel = "मौसम",
        humidityLabel = "नमी", rainLabel = "बारिश", windLabel = "हवा",
        aiLeafScanBadge = "AI पत्ती स्कैन", checkLeafHealth = "फसल पत्ती स्वास्थ्य जांचें",
        checkLeafDesc = "लक्षण और जैविक उपाय जानने के लिए पत्ती की फ़ोटो लें।",
        smartFarmTools = "स्मार्ट कृषि उपकरण",
        toolIrrigation = "सिंचाई", toolFertilizer = "उर्वरक", toolCalendar = "कैलेंडर",
        toolProfit = "लाभ", toolMarket = "बाज़ार", toolShops = "दुकानें",
        askAiTitle = "ManaForm AI सहायक से पूछें", askAiDesc = "अपनी भाषा में फसल सलाह पाएं",
        recentScansTitle = "हाल के स्कैन", statusHealthy = "स्वस्थ", statusUncertain = "अनिश्चित", statusDetected = "जांच आवश्यक",
        exploreTitle = "सभी उपकरण", exploreSubtitle = "फसल निगरानी और योजना",
        scanTitle = "AI पत्ती रोग स्कैन", btnCamera = "कैमरा", btnGallery = "गैलरी", btnAnalyze = "रोग जांचें", analyzingText = "विश्लेषण जारी...",
        symptomsTitle = "लक्षण", causesTitle = "संभावित कारण", preventionTitle = "बचाव",
        organicRemediesTitle = "जैविक उपाय", chemicalGuidanceTitle = "रासायनिक सलाह (लेबल और विशेषज्ञ से जांचें)", recoveryStepsTitle = "आगे के कदम",
        assistantTitle = "AI सहायक", assistantInputPlaceholder = "फसल के बारे में पूछें...", thinkingText = "सोच रहा है...",
        activitiesTitle = "मेरी गतिविधियाँ", tabScans = "स्कैन", tabReminders = "रिमाइंडर", tabProfits = "लाभ",
        profileTitle = "किसान प्रोफ़ाइल", notificationsTitle = "सूचना सेटिंग्स", btnSaveProfile = "प्रोफ़ाइल सहेजें",
        profileBadgeFarmer = "पंजीकृत किसान", btnRetry = "पुनः प्रयास करें"
    )

    private val tamil = english.copy(
        navHome = "முகப்பு", navExplore = "கருவிகள்", navAssistant = "AI உதவி", navActivities = "செயல்", navProfile = "சுயவிவரம்",
        regTitle = "விவசாயி பதிவு", regSubtitle = "உங்கள் மொழியில் ManaForm பயன்படுத்த விவரங்களை உள்ளிடவும்.",
        labelFullName = "விவசாயி பெயர்", placeholderFullName = "உங்கள் முழுப் பெயரை உள்ளிடவும்",
        labelPhone = "தொலைபேசி எண்", hintPhoneUnverified = "தொடர்பு எண் மட்டுமே — OTP தேவையில்லை",
        labelState = "மாநிலம்", placeholderState = "மாநிலத்தைத் தேர்ந்தெடுக்கவும்",
        labelDistrict = "மாவட்டம்", placeholderDistrict = "மாவட்டத்தைத் தேர்ந்தெடுக்கவும்", hintSelectStateFirst = "முதலில் மாநிலத்தைத் தேர்ந்தெடுக்கவும்",
        labelLanguage = "விருப்ப மொழி", searchPlaceholder = "தேடுக...",
        btnContinue = "ManaForm-ல் தொடரவும்",
        greetingPrefix = "வணக்கம்", weatherLabel = "வானிலை", humidityLabel = "ஈரப்பதம்", rainLabel = "மழை", windLabel = "காற்று",
        smartFarmTools = "விவசாயக் கருவிகள்", toolIrrigation = "பாசனம்", toolFertilizer = "உரம்", toolCalendar = "நாட்காட்டி",
        toolProfit = "இலாபம்", toolMarket = "சந்தை", toolShops = "கடைகள்",
        symptomsTitle = "அறிகுறிகள்", causesTitle = "காரணங்கள்", preventionTitle = "தடுப்பு",
        organicRemediesTitle = "இயற்கை தீர்வுகள்", chemicalGuidanceTitle = "ரசாயன வழிகாட்டுதல்", recoveryStepsTitle = "அடுத்த படிகள்",
        btnSaveProfile = "சுயவிவரத்தை சேமி", profileBadgeFarmer = "பதிவுசெய்த விவசாயி"
    )

    private val kannada = english.copy(
        navHome = "ಮುಖಪುಟ", navExplore = "ಸಾಧನಗಳು", navAssistant = "AI ಸಹಾಯ", navActivities = "ಚಟುವಟಿಕೆ", navProfile = "ಪ್ರೊಫೈಲ್",
        regTitle = "ರೈತ ನೋಂದಣಿ", regSubtitle = "ನಿಮ್ಮ ಭಾಷೆಯಲ್ಲಿ ManaForm ಬಳಸಲು ವಿವರಗಳನ್ನು ನಮೂದಿಸಿ.",
        labelFullName = "ರೈತರ ಹೆಸರು", placeholderFullName = "ನಿಮ್ಮ ಪೂರ್ಣ ಹೆಸರನ್ನು ನಮೂದಿಸಿ",
        labelPhone = "ಫೋನ್ ಸಂಖ್ಯೆ", hintPhoneUnverified = "ಸಂಪರ್ಕ ಸಂಖ್ಯೆ ಮಾತ್ರ — OTP ಅಗತ್ಯವಿಲ್ಲ",
        labelState = "ರಾಜ್ಯ", placeholderState = "ನಿಮ್ಮ ರಾಜ್ಯ ಆಯ್ಕೆಮಾಡಿ",
        labelDistrict = "ಜಿಲ್ಲೆ", placeholderDistrict = "ನಿಮ್ಮ ಜಿಲ್ಲೆ ಆಯ್ಕೆಮಾಡಿ", hintSelectStateFirst = "ಮೊದಲು ರಾಜ್ಯ ಆಯ್ಕೆಮಾಡಿ",
        labelLanguage = "ಆದ್ಯತೆಯ ಭಾಷೆ", btnContinue = "ManaForm ಗೆ ಮುಂದುವರಿಯಿರಿ",
        greetingPrefix = "ನಮಸ್ಕಾರ", weatherLabel = "ಹವಾಮಾನ", humidityLabel = "ತೇವಾಂಶ", rainLabel = "ಮಳೆ", windLabel = "ಗಾಳಿ",
        smartFarmTools = "ಕೃಷಿ ಸಾಧನಗಳು", toolIrrigation = "ನೀರಾವರಿ", toolFertilizer = "ಗೊಬ್ಬರ", toolCalendar = "ಕ್ಯಾಲೆಂಡರ್",
        toolProfit = "ಲಾಭ", toolMarket = "ಮಾರುಕಟ್ಟೆ", toolShops = "ಅಂಗಡಿಗಳು",
        symptomsTitle = "ಲಕ್ಷಣಗಳು", causesTitle = "ಕಾರಣಗಳು", preventionTitle = "ತಡೆಗಟ್ಟುವಿಕೆ",
        organicRemediesTitle = "ಸಾವಯವ ಪರಿಹಾರಗಳು", chemicalGuidanceTitle = "ರಾಸಾಯನಿಕ ಮಾರ್ಗದರ್ಶನ", recoveryStepsTitle = "ಮುಂದಿನ ಹಂತಗಳು",
        btnSaveProfile = "ಪ್ರೊಫೈಲ್ ಉಳಿಸಿ", profileBadgeFarmer = "ನೋಂದಾಯಿತ ರೈತ"
    )

    private val malayalam = english.copy(
        navHome = "ഹോം", navExplore = "ടൂളുകൾ", navAssistant = "AI സഹായം", navActivities = "പ്രവർത്തനം", navProfile = "പ്രൊഫൈൽ",
        regTitle = "കർഷക രജിസ്ട്രേഷൻ", regSubtitle = "നിങ്ങളുടെ ഭാഷയിൽ ManaForm ഉപയോഗിക്കാൻ വിവരങ്ങൾ നൽകുക.",
        labelFullName = "കർഷകന്റെ പേര്", placeholderFullName = "നിങ്ങളുടെ പൂർണ്ണ പേര് നൽകുക",
        labelPhone = "ഫോൺ നമ്പർ", hintPhoneUnverified = "ബന്ധപ്പെടാനുള്ള നമ്പർ മാത്രം — OTP ആവശ്യമില്ല",
        labelState = "സംസ്ഥാനം", placeholderState = "സംസ്ഥാനം തിരഞ്ഞെടുക്കുക",
        labelDistrict = "ജില്ല", placeholderDistrict = "ജില്ല തിരഞ്ഞെടുക്കുക", hintSelectStateFirst = "ആദ്യം സംസ്ഥാനം തിരഞ്ഞെടുക്കുക",
        labelLanguage = "ഇഷ്ടഭാഷ", btnContinue = "ManaForm ലേക്ക് തുടരുക",
        greetingPrefix = "നമസ്കാരം", weatherLabel = "കാലാവസ്ഥ", humidityLabel = "ആർദ്രത", rainLabel = "മഴ", windLabel = "കാറ്റ്",
        smartFarmTools = "കാർഷിക ഉപകരണങ്ങൾ", toolIrrigation = "ജലസേചനം", toolFertilizer = "വളം", toolCalendar = "കലണ്ടർ",
        toolProfit = "ലാഭം", toolMarket = "വിപണി", toolShops = "കടകൾ",
        btnSaveProfile = "പ്രൊഫൈൽ സംരക്ഷിക്കുക", profileBadgeFarmer = "രജിസ്റ്റർ ചെയ്ത കർഷകൻ"
    )

    private val marathi = english.copy(
        navHome = "होम", navExplore = "साधने", navAssistant = "AI मदत", navActivities = "नोंदी", navProfile = "प्रोफाइल",
        regTitle = "शेतकरी नोंदणी", regSubtitle = "तुमच्या भाषेत ManaForm वापरण्यासाठी माहिती भरा.",
        labelFullName = "शेतकऱ्याचे नाव", placeholderFullName = "तुमचे पूर्ण नाव लिहा",
        labelPhone = "फोन नंबर", hintPhoneUnverified = "फक्त संपर्क क्रमांक — OTP आवश्यक नाही",
        labelState = "राज्य", placeholderState = "राज्य निवडा",
        labelDistrict = "जिल्हा", placeholderDistrict = "जिल्हा निवडा", hintSelectStateFirst = "आधी राज्य निवडा",
        labelLanguage = "पसंतीची भाषा", btnContinue = "ManaForm वर पुढे जा",
        greetingPrefix = "नमस्कार", weatherLabel = "हवामान", humidityLabel = "आर्द्रता", rainLabel = "पाऊस", windLabel = "वारा",
        smartFarmTools = "स्मार्ट शेती साधने", toolIrrigation = "सिंचन", toolFertilizer = "खते", toolCalendar = "कॅलेंडर",
        toolProfit = "नफा", toolMarket = "बाजार", toolShops = "दुकाने",
        btnSaveProfile = "प्रोफाइल जतन करा", profileBadgeFarmer = "नोंदणीकृत शेतकरी"
    )

    private val bengali = english.copy(
        navHome = "হোম", navExplore = "টুলস", navAssistant = "AI সহায়তা", navActivities = "কার্যক্রম", navProfile = "প্রোফাইল",
        regTitle = "কৃষক নিবন্ধন", regSubtitle = "আপনার ভাষায় ManaForm ব্যবহার করতে তথ্য দিন।",
        labelFullName = "কৃষকের নাম", placeholderFullName = "আপনার পূর্ণ নাম লিখুন",
        labelPhone = "ফোন নম্বর", hintPhoneUnverified = "শুধু যোগাযোগের নম্বর — OTP প্রয়োজন নেই",
        labelState = "রাজ্য", placeholderState = "রাজ্য নির্বাচন করুন",
        labelDistrict = "জেলা", placeholderDistrict = "জেলা নির্বাচন করুন", hintSelectStateFirst = "আগে রাজ্য নির্বাচন করুন",
        labelLanguage = "পছন্দের ভাষা", btnContinue = "ManaForm এ এগিয়ে যান",
        greetingPrefix = "নমস্কার", weatherLabel = "আবহাওয়া", humidityLabel = "আর্দ্রতা", rainLabel = "বৃষ্টি", windLabel = "বাতাস",
        smartFarmTools = "কৃষি সরঞ্জাম", toolIrrigation = "সেচ", toolFertilizer = "সার", toolCalendar = "ক্যালেন্ডার",
        toolProfit = "লাভ", toolMarket = "বাজার", toolShops = "দোকান",
        btnSaveProfile = "প্রোফাইল সংরক্ষণ করুন", profileBadgeFarmer = "নিবন্ধিত কৃষক"
    )

    private val gujarati = english.copy(
        navHome = "હોમ", navExplore = "સાધનો", navAssistant = "AI મદદ", navActivities = "પ્રવૃત્તિ", navProfile = "પ્રોફાઇલ",
        regTitle = "ખેડૂત નોંધણી", regSubtitle = "તમારી ભાષામાં ManaForm વાપરવા વિગતો દાખલ કરો.",
        labelFullName = "ખેડૂતનું નામ", placeholderFullName = "તમારું પૂરું નામ લખો",
        labelPhone = "ફોન નંબર", hintPhoneUnverified = "ફક્ત સંપર્ક નંબર — OTP જરૂરી નથી",
        labelState = "રાજ્ય", placeholderState = "રાજ્ય પસંદ કરો",
        labelDistrict = "જિલ્લો", placeholderDistrict = "જિલ્લો પસંદ કરો", hintSelectStateFirst = "પહેલા રાજ્ય પસંદ કરો",
        labelLanguage = "પસંદગીની ભાષા", btnContinue = "ManaForm પર આગળ વધો",
        greetingPrefix = "નમસ્તે", weatherLabel = "હવામાન", humidityLabel = "ભેજ", rainLabel = "વરસાદ", windLabel = "પવન",
        smartFarmTools = "ખેતી સાધનો", toolIrrigation = "સિંચાઈ", toolFertilizer = "ખાતર", toolCalendar = "કેલેન્ડર",
        toolProfit = "નફો", toolMarket = "બજાર", toolShops = "દુકાનો",
        btnSaveProfile = "પ્રોફાઇલ સાચવો", profileBadgeFarmer = "નોંધાયેલ ખેડૂત"
    )

    private val punjabi = english.copy(
        navHome = "ਹੋਮ", navExplore = "ਟੂਲ", navAssistant = "AI ਮਦਦ", navActivities = "ਗਤੀਵਿਧੀ", navProfile = "ਪ੍ਰੋਫਾਈਲ",
        regTitle = "ਕਿਸਾਨ ਰਜਿਸਟ੍ਰੇਸ਼ਨ", regSubtitle = "ਆਪਣੀ ਭਾਸ਼ਾ ਵਿੱਚ ManaForm ਵਰਤਣ ਲਈ ਵੇਰਵੇ ਭਰੋ।",
        labelFullName = "ਕਿਸਾਨ ਦਾ ਨਾਮ", placeholderFullName = "ਆਪਣਾ ਪੂਰਾ ਨਾਮ ਲਿਖੋ",
        labelPhone = "ਫ਼ੋਨ ਨੰਬਰ", hintPhoneUnverified = "ਸਿਰਫ਼ ਸੰਪਰਕ ਨੰਬਰ — OTP ਦੀ ਲੋੜ ਨਹੀਂ",
        labelState = "ਰਾਜ", placeholderState = "ਰਾਜ ਚੁਣੋ",
        labelDistrict = "ਜ਼ਿਲ੍ਹਾ", placeholderDistrict = "ਜ਼ਿਲ੍ਹਾ ਚੁਣੋ", hintSelectStateFirst = "ਪਹਿਲਾਂ ਰਾਜ ਚੁਣੋ",
        labelLanguage = "ਪਸੰਦੀਦਾ ਭਾਸ਼ਾ", btnContinue = "ManaForm ਵਿੱਚ ਅੱਗੇ ਵਧੋ",
        greetingPrefix = "ਸਤ ਸ੍ਰੀ ਅਕਾਲ", weatherLabel = "ਮੌਸਮ", humidityLabel = "ਨਮੀ", rainLabel = "ਮੀਂਹ", windLabel = "ਹਵਾ",
        smartFarmTools = "ਖੇਤੀ ਸੰਦ", toolIrrigation = "ਸਿੰਚਾਈ", toolFertilizer = "ਖਾਦ", toolCalendar = "ਕੈਲੰਡਰ",
        toolProfit = "ਲਾਭ", toolMarket = "ਮੰਡੀ", toolShops = "ਦੁਕਾਨਾਂ",
        btnSaveProfile = "ਪ੍ਰੋਫਾਈਲ ਸੰਭਾਲੋ", profileBadgeFarmer = "ਰਜਿਸਟਰਡ ਕਿਸਾਨ"
    )

    private val odia = english.copy(
        navHome = "ହୋମ୍", navExplore = "ଟୁଲ୍ସ", navAssistant = "AI ସହାୟତା", navActivities = "କାର୍ଯ୍ୟ", navProfile = "ପ୍ରୋଫାଇଲ୍",
        regTitle = "କୃଷକ ପଞ୍ଜୀକରଣ", regSubtitle = "ଆପଣଙ୍କ ଭାଷାରେ ManaForm ବ୍ୟବହାର କରିବାକୁ ବିବରଣୀ ଦିଅନ୍ତୁ।",
        labelFullName = "କୃଷକଙ୍କ ନାମ", placeholderFullName = "ଆପଣଙ୍କ ପୂର୍ଣ୍ଣ ନାମ ଲେଖନ୍ତୁ",
        labelPhone = "ଫୋନ୍ ନମ୍ବର", hintPhoneUnverified = "କେବଳ ଯୋଗାଯୋଗ ନମ୍ବର — OTP ଆବଶ୍ୟକ ନାହିଁ",
        labelState = "ରାଜ୍ୟ", placeholderState = "ରାଜ୍ୟ ବାଛନ୍ତୁ",
        labelDistrict = "ଜିଲ୍ଲା", placeholderDistrict = "ଜିଲ୍ଲା ବାଛନ୍ତୁ", hintSelectStateFirst = "ପ୍ରଥମେ ରାଜ୍ୟ ବାଛନ୍ତୁ",
        labelLanguage = "ପସନ୍ଦର ଭାଷା", btnContinue = "ManaForm କୁ ଯାଆନ୍ତୁ",
        greetingPrefix = "ନମସ୍କାର", weatherLabel = "ପାଣିପାଗ", humidityLabel = "ଆର୍ଦ୍ରତା", rainLabel = "ବର୍ଷା", windLabel = "ପବନ",
        smartFarmTools = "କୃଷି ଉପକରଣ", toolIrrigation = "ଜଳସେଚନ", toolFertilizer = "ସାର", toolCalendar = "କ୍ୟାଲେଣ୍ଡର",
        toolProfit = "ଲାଭ", toolMarket = "ବଜାର", toolShops = "ଦୋକାନ",
        btnSaveProfile = "ପ୍ରୋଫାଇଲ୍ ସେଭ୍ କରନ୍ତୁ", profileBadgeFarmer = "ପଞ୍ଜୀକୃତ କୃଷକ"
    )

    private val urdu = english.copy(
        navHome = "ہوم", navExplore = "ٹولز", navAssistant = "AI مدد", navActivities = "سرگرمی", navProfile = "پروفائل",
        regTitle = "کسان رجسٹریشن", regSubtitle = "اپنی زبان میں ManaForm استعمال کرنے کے لیے تفصیلات درج کریں۔",
        labelFullName = "کسان کا نام", placeholderFullName = "اپنا پورا نام درج کریں",
        labelPhone = "فون نمبر", hintPhoneUnverified = "صرف رابطہ نمبر — OTP ضروری نہیں",
        labelState = "ریاست", placeholderState = "اپنی ریاست منتخب کریں",
        labelDistrict = "ضلع", placeholderDistrict = "اپنا ضلع منتخب کریں", hintSelectStateFirst = "پہلے ریاست منتخب کریں",
        labelLanguage = "پسندیدہ زبان", btnContinue = "ManaForm پر جاری رکھیں",
        greetingPrefix = "آداب", weatherLabel = "موسم", humidityLabel = "نمی", rainLabel = "بارش", windLabel = "ہوا",
        smartFarmTools = "زرعی آلات", toolIrrigation = "آبپاشی", toolFertilizer = "کھاد", toolCalendar = "کیلنڈر",
        toolProfit = "منافع", toolMarket = "منڈی", toolShops = "دکانیں",
        btnSaveProfile = "پروفائل محفوظ کریں", profileBadgeFarmer = "رجسٹرڈ کسان"
    )
}
