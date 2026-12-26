package com.cyberraksha.ai.core

/**
 * Complete translation catalog for all 24 supported languages:
 * English + Hinglish + all 22 Eighth-Schedule Indian languages (zero empty fallthroughs).
 */
object AppStringsCatalog {
    fun forLanguage(lang: AppLanguage): AppStrings = when (lang) {
        AppLanguage.ENGLISH -> AppStrings(language = lang)

        AppLanguage.HINGLISH -> AppStrings(
            language = lang,
            navHome = "Ghar", navShields = "Suraksha", navCheck = "Jaanch", navAlerts = "Alert", navFamily = "Parivar",
            callGuardian = "Guardian Call", call1930 = "1930 Madad",
            goldenRule = "Kabhi bhi OTP, UPI PIN, ATM PIN ya password kisi ko mat batayein.",
            alertThreatTitle = "Scam Khatra Mila",
            doNotActionLabel = "OTP, PIN share mat karo aur anjan link mat kholo.",
            reportBtn = "Report Karo",
            shieldsActive = "Suraksha Chalu", partialCoverage = "Aanshik Suraksha",
            actionNeeded = "Kadam Zaroori", atRisk = "Khatre Mein", protectionPaused = "Ruka Hua",
            settingsTitle = "Setting", languageTitle = "App Bhasha", searchLanguage = "Bhasha khojein", closeBtn = "Band",
            callShieldTitle = "Call Suraksha", safetyToolkitTitle = "Suraksha Toolkit", keypadShieldTitle = "Parivar Suraksha",
            onboardingActionWarning = "KADAM ZAROORI: Kuch mukhya suraksha permissions abhi nahi mili hain.",
            lightThemeLabel = "Halki Theme", reducedMotionLabel = "Kam Animation", elderlyModeLabel = "Buzurg Mode", soundsLabel = "Tap Awaaz",
            tabEmail = "E-mail", tabSettings = "Setting",
            blockBtn = "Block Karo", unblockBtn = "Unblock Karo", notSpamBtn = "Spam Nahi"
        )

        AppLanguage.HINDI -> AppStrings(
            language = lang,
            navHome = "होम", navShields = "शील्ड", navCheck = "जांच", navAlerts = "अलर्ट", navFamily = "परिवार",
            callGuardian = "कॉल अभिभावक", call1930 = "1930 मदद",
            goldenRule = "किसी के साथ भी OTP, UPI PIN, ATM PIN या पासवर्ड साझा न करें।",
            alertThreatTitle = "धोखाधड़ी का खतरा मिला",
            doNotActionLabel = "OTP या PIN साझा न करें और अज्ञात लिंक न खोलें।",
            reportBtn = "रिपोर्ट करें",
            shieldsActive = "सुरक्षा सक्रिय", partialCoverage = "आंशिक सुरक्षा",
            actionNeeded = "कार्रवाई आवश्यक", atRisk = "खतरे में", protectionPaused = "सुरक्षा रुकी",
            settingsTitle = "सेटिंग्स", languageTitle = "ऐप की भाषा", searchLanguage = "भाषा खोजें", closeBtn = "बंद करें",
            callShieldTitle = "कॉल सुरक्षा", safetyToolkitTitle = "सुरक्षा टूलकिट", keypadShieldTitle = "परिवार सुरक्षा",
            onboardingActionWarning = "कार्रवाई आवश्यक: कुछ मुख्य सुरक्षा अनुमतियाँ अभी नहीं दी गई हैं।",
            lightThemeLabel = "लाइट थीम", reducedMotionLabel = "कम एनीमेशन", elderlyModeLabel = "बुजुर्ग मोड", soundsLabel = "टच ध्वनि",
            tabEmail = "ईमेल", tabSettings = "सेटिंग्स",
            blockBtn = "ब्लॉक करें", unblockBtn = "अनब्लॉक करें", notSpamBtn = "स्पैम नहीं"
        )

        AppLanguage.BENGALI -> AppStrings(
            language = lang,
            navHome = "হোম", navShields = "সুরক্ষা", navCheck = "যাচাই", navAlerts = "সতর্কতা", navFamily = "পরিবার",
            callGuardian = "অভিভাবককে কল", call1930 = "1930 সাহায্য",
            goldenRule = "কাউকে কখনো OTP, UPI PIN, ATM PIN বা পাসওয়ার্ড দেবেন না।",
            alertThreatTitle = "প্রতারণার ঝুঁকি শনাক্ত",
            doNotActionLabel = "OTP বা PIN দেবেন না এবং অজানা লিঙ্ক খুলবেন না।",
            reportBtn = "রিপোর্ট করুন",
            shieldsActive = "সুরক্ষা সক্রিয়", partialCoverage = "আংশিক সুরক্ষা",
            actionNeeded = "ব্যবস্থা প্রয়োজন", atRisk = "ঝুঁকিপূর্ণ", protectionPaused = "সুরক্ষা বন্ধ",
            settingsTitle = "সেটিংস", languageTitle = "অ্যাপের ভাষা", searchLanguage = "ভাষা খুঁজুন", closeBtn = "বন্ধ করুন",
            callShieldTitle = "কল সুরক্ষা", safetyToolkitTitle = "সুরক্ষা টুলকিট", keypadShieldTitle = "পরিবার সুরক্ষা",
            onboardingActionWarning = "ব্যবস্থা প্রয়োজন: কিছু মূল সুরক্ষা অনুমতি এখনও দেওয়া হয়নি।",
            lightThemeLabel = "হালকা থিম", reducedMotionLabel = "কম অ্যানিমেশন", elderlyModeLabel = "প্রবীণ মোড", soundsLabel = "ট্যাপ সাউন্ড",
            tabEmail = "ইমেইল", tabSettings = "সেটিংস",
            blockBtn = "ব্লক", unblockBtn = "আনব্লক", notSpamBtn = "স্প্যাম নয়"
        )

        AppLanguage.TELUGU -> AppStrings(
            language = lang,
            navHome = "హోమ్", navShields = "రక్షణ", navCheck = "తనిఖీ", navAlerts = "హెచ్చరికలు", navFamily = "కుటుంబం",
            callGuardian = "సంరక్షకులకు కాల్", call1930 = "1930 సహాయం",
            goldenRule = "OTP, UPI PIN, ATM PIN లేదా పాస్‌వర్డ్ ఎవరితోనూ పంచుకోకండి.",
            alertThreatTitle = "మోసం ముప్పు గుర్తించబడింది",
            doNotActionLabel = "OTP లేదా PIN ఇవ్వకండి, తెలియని లింకులు తెరవకండి.",
            reportBtn = "నివేదించండి",
            shieldsActive = "రక్షణ సక్రియం", partialCoverage = "పాక్షిక రక్షణ",
            actionNeeded = "చర్య అవసరం", atRisk = "ప్రమాదంలో", protectionPaused = "నిలిపివేయబడింది",
            settingsTitle = "సెట్టింగ్‌లు", languageTitle = "యాప్ భాష", searchLanguage = "భాష వెతకండి", closeBtn = "మూసివేయి",
            callShieldTitle = "కాల్ రక్షణ", safetyToolkitTitle = "భద్రతా టూల్‌కిట్", keypadShieldTitle = "కుటుంబ రక్షణ",
            onboardingActionWarning = "చర్య అవసరం: కొన్ని ముఖ్య భద్రతా అనుమతులు ఇంకా ఇవ్వలేదు.",
            lightThemeLabel = "లైట్ థీమ్", reducedMotionLabel = "తక్కువ యానిమేషన్", elderlyModeLabel = "పెద్దల మోడ్", soundsLabel = "టచ్ శబ్దం",
            tabEmail = "ఈమెయిల్", tabSettings = "సెట్టింగ్‌లు",
            blockBtn = "బ్లాక్", unblockBtn = "అన్‌బ్లాక్", notSpamBtn = "స్పామ్ కాదు"
        )

        AppLanguage.MARATHI -> AppStrings(
            language = lang,
            navHome = "होम", navShields = "सुरक्षा", navCheck = "तपासणी", navAlerts = "सूचना", navFamily = "कुटुंब",
            callGuardian = "पालकांना कॉल", call1930 = "1930 मदत",
            goldenRule = "OTP, UPI PIN, ATM PIN किंवा पासवर्ड कोणाशीही शेअर करू नका.",
            alertThreatTitle = "फसवणुकीचा धोका आढळला",
            doNotActionLabel = "OTP किंवा PIN देऊ नका आणि अनोळखी लिंक उघडू नका.",
            reportBtn = "तक्रार करा",
            shieldsActive = "सुरक्षा सुरू", partialCoverage = "अंशतः सुरक्षा",
            actionNeeded = "कृती आवश्यक", atRisk = "धोक्यात", protectionPaused = "थांबलेले",
            settingsTitle = "सेटिंग्ज", languageTitle = "अॅप भाषा", searchLanguage = "भाषा शोधा", closeBtn = "बंद करा",
            callShieldTitle = "कॉल सुरक्षा", safetyToolkitTitle = "सुरक्षा टूलकिट", keypadShieldTitle = "कुटुंब सुरक्षा",
            onboardingActionWarning = "कृती आवश्यक: काही मुख्य सुरक्षा परवानग्या अद्याप दिलेल्या नाहीत.",
            lightThemeLabel = "लाईट थीम", reducedMotionLabel = "कमी अ‍ॅनिमेशन", elderlyModeLabel = "ज्येष्ठ मोड", soundsLabel = "टच आवाज",
            tabEmail = "ईमेल", tabSettings = "सेटिंग्ज",
            blockBtn = "ब्लॉक", unblockBtn = "अनब्लॉक", notSpamBtn = "स्पॅम नाही"
        )

        AppLanguage.TAMIL -> AppStrings(
            language = lang,
            navHome = "முகப்பு", navShields = "கவசம்", navCheck = "சரிபார்", navAlerts = "எச்சரிக்கை", navFamily = "குடும்பம்",
            callGuardian = "பாதுகாவலர் அழைப்பு", call1930 = "1930 உதவி",
            goldenRule = "OTP, UPI PIN, ATM PIN அல்லது கடவுச்சொல்லை யாரிடமும் பகிர வேண்டாம்.",
            alertThreatTitle = "மோசடி அபாயம் கண்டறியப்பட்டது",
            doNotActionLabel = "OTP அல்லது PIN பகிராதீர்கள்; அறியாத இணைப்புகளை திறக்காதீர்கள்.",
            reportBtn = "புகார் செய்",
            shieldsActive = "பாதுகாப்பு இயக்கம்", partialCoverage = "பகுதி பாதுகாப்பு",
            actionNeeded = "நடவடிக்கை தேவை", atRisk = "ஆபத்தில்", protectionPaused = "நிறுத்தப்பட்டது",
            settingsTitle = "அமைப்புகள்", languageTitle = "செயலி மொழி", searchLanguage = "மொழி தேடு", closeBtn = "மூடு",
            callShieldTitle = "அழைப்பு பாதுகாப்பு", safetyToolkitTitle = "பாதுகாப்பு கருவிகள்", keypadShieldTitle = "குடும்ப பாதுகாப்பு",
            onboardingActionWarning = "நடவடிக்கை தேவை: சில முக்கிய பாதுகாப்பு அனுமதிகள் வழங்கப்படவில்லை.",
            lightThemeLabel = "ஒளி தீம்", reducedMotionLabel = "குறைந்த அனிமேஷன்", elderlyModeLabel = "முதியோர் முறை", soundsLabel = "ஒலி",
            tabEmail = "மின்னஞ்சல்", tabSettings = "அமைப்புகள்",
            blockBtn = "தடு", unblockBtn = "தடுப்பு நீக்கு", notSpamBtn = "ஸ்பேம் அல்ல"
        )

        AppLanguage.URDU -> AppStrings(
            language = lang,
            navHome = "ہوم", navShields = "حفاظت", navCheck = "جانچ", navAlerts = "انتباہ", navFamily = "خاندان",
            callGuardian = "سرپرست کو کال", call1930 = "1930 مدد",
            goldenRule = "کبھی بھی کسی کے ساتھ OTP، UPI PIN، ATM PIN یا پاس ورڈ شیئر نہ کریں۔",
            alertThreatTitle = "دھوکہ دہی کا خطرہ ملا",
            doNotActionLabel = "OTP یا PIN شیئر نہ کریں اور نامعلوم لنک نہ کھولیں۔",
            reportBtn = "رپورٹ کریں",
            shieldsActive = "حفاظت فعال", partialCoverage = "جزوی حفاظت",
            actionNeeded = "کارروائی درکار", atRisk = "خطرے میں", protectionPaused = "معطل",
            settingsTitle = "ترتیبات", languageTitle = "ایپ کی زبان", searchLanguage = "زبان تلاش کریں", closeBtn = "بند کریں",
            callShieldTitle = "کال حفاظت", safetyToolkitTitle = "حفاظتی ٹول کٹ", keypadShieldTitle = "خاندانی حفاظت",
            onboardingActionWarning = "کارروائی درکار: کچھ بنیادی حفاظتی اجازتیں ابھی نہیں دی گئیں۔",
            lightThemeLabel = "لائٹ تھیم", reducedMotionLabel = "کم حرکت", elderlyModeLabel = "بزرگ موڈ", soundsLabel = "آواز",
            tabEmail = "ای میل", tabSettings = "ترتیبات",
            blockBtn = "بلاک", unblockBtn = "ان بلاک", notSpamBtn = "اسپام نہیں"
        )

        AppLanguage.GUJARATI -> AppStrings(
            language = lang,
            navHome = "હોમ", navShields = "સુરક્ષા", navCheck = "તપાસ", navAlerts = "એલર્ટ", navFamily = "પરિવાર",
            callGuardian = "વાલીને કૉલ", call1930 = "1930 મદદ",
            goldenRule = "OTP, UPI PIN, ATM PIN અથવા પાસવર્ડ ક્યારેય કોઈની સાથે શેર કરશો નહીં.",
            alertThreatTitle = "છેતરપિંડીનું જોખમ મળ્યું",
            doNotActionLabel = "OTP કે PIN શેર ન કરો અને અજાણી લિંક ન ખોલો.",
            reportBtn = "રિપોર્ટ કરો",
            shieldsActive = "સુરક્ષા ચાલુ", partialCoverage = "આંશિક સુરક્ષા",
            actionNeeded = "પગલાં જરૂરી", atRisk = "જોખમમાં", protectionPaused = "રોકેલું",
            settingsTitle = "સેટિંગ્સ", languageTitle = "એપ ભાષા", searchLanguage = "ભાષા શોધો", closeBtn = "બંધ કરો",
            callShieldTitle = "કૉલ સુરક્ષા", safetyToolkitTitle = "સુરક્ષા ટૂલકિટ", keypadShieldTitle = "પરિવાર સુરક્ષા",
            onboardingActionWarning = "પગલાં જરૂરી: કેટલીક મુખ્ય સુરક્ષા પરવાનગીઓ બાકી છે.",
            lightThemeLabel = "લાઇટ થીમ", reducedMotionLabel = "ઓછું એનિમેશન", elderlyModeLabel = "વડીલ મોડ", soundsLabel = "ટચ અવાજ",
            tabEmail = "ઇમેઇલ", tabSettings = "સેટિંગ્સ",
            blockBtn = "બ્લોક", unblockBtn = "અનબ્લોક", notSpamBtn = "સ્પામ નથી"
        )

        AppLanguage.KANNADA -> AppStrings(
            language = lang,
            navHome = "ಮುಖಪುಟ", navShields = "ರಕ್ಷಣೆ", navCheck = "ಪರಿಶೀಲಿಸಿ", navAlerts = "ಎಚ್ಚರಿಕೆ", navFamily = "ಕುಟುಂಬ",
            callGuardian = "ಪೋಷಕರಿಗೆ ಕರೆ", call1930 = "1930 ಸಹಾಯ",
            goldenRule = "OTP, UPI PIN, ATM PIN ಅಥವಾ ಪಾಸ್‌ವರ್ಡ್ ಅನ್ನು ಯಾರೊಂದಿಗೂ ಹಂಚಿಕೊಳ್ಳಬೇಡಿ.",
            alertThreatTitle = "ವಂಚನೆ ಅಪಾಯ ಪತ್ತೆಯಾಗಿದೆ",
            doNotActionLabel = "OTP ಅಥವಾ PIN ನೀಡಬೇಡಿ ಮತ್ತು ಅಜ್ಞಾತ ಲಿಂಕ್ ತೆರೆಯಬೇಡಿ.",
            reportBtn = "ವರದಿ ಮಾಡಿ",
            shieldsActive = "ರಕ್ಷಣೆ ಸಕ್ರಿಯ", partialCoverage = "ಭಾಗಶಃ ರಕ್ಷಣೆ",
            actionNeeded = "ಕ್ರಮ ಅಗತ್ಯ", atRisk = "ಅಪಾಯದಲ್ಲಿ", protectionPaused = "ವಿರಾಮಗೊಂಡಿದೆ",
            settingsTitle = "ಸೆಟ್ಟಿಂಗ್‌ಗಳು", languageTitle = "ಆ್ಯಪ್ ಭಾಷೆ", searchLanguage = "ಭಾಷೆ ಹುಡುಕಿ", closeBtn = "ಮುಚ್ಚಿ",
            callShieldTitle = "ಕರೆ ರಕ್ಷಣೆ", safetyToolkitTitle = "ಸುರಕ್ಷತಾ ಟೂಲ್‌ಕಿಟ್", keypadShieldTitle = "ಕುಟುಂಬ ರಕ್ಷಣೆ",
            onboardingActionWarning = "ಕ್ರಮ ಅಗತ್ಯ: ಕೆಲವು ಮುಖ್ಯ ಭದ್ರತಾ ಅನುಮತಿಗಳು ಇನ್ನೂ ನೀಡಿಲ್ಲ.",
            lightThemeLabel = "ಲೈಟ್ ಥೀಮ್", reducedMotionLabel = "ಕಡಿಮೆ ಅನಿಮೇಷನ್", elderlyModeLabel = "ಹಿರಿಯರ ಮೋಡ್", soundsLabel = "ಟಚ್ ಶಬ್ದ",
            tabEmail = "ಇಮೇಲ್", tabSettings = "ಸೆಟ್ಟಿಂಗ್‌ಗಳು",
            blockBtn = "ಬ್ಲಾಕ್", unblockBtn = "ಅನ್‌ಬ್ಲಾక్", notSpamBtn = "ಸ್ಪ್ಯಾಮ್ ಅಲ್ಲ"
        )

        AppLanguage.MALAYALAM -> AppStrings(
            language = lang,
            navHome = "ഹോം", navShields = "സുരക്ഷ", navCheck = "പരിശോധന", navAlerts = "മുന്നറിയിപ്പ്", navFamily = "കുടുംബം",
            callGuardian = "രക്ഷകർത്താവിനെ വിളിക്കൂ", call1930 = "1930 സഹായം",
            goldenRule = "OTP, UPI PIN, ATM PIN, പാസ്‌വേഡ് എന്നിവ ആരോടും പങ്കിടരുത്.",
            alertThreatTitle = "തട്ടിപ്പ് ഭീഷണി കണ്ടെത്തി",
            doNotActionLabel = "OTP/PIN പങ്കിടരുത്, അറിയാത്ത ലിങ്കുകൾ തുറക്കരുത്.",
            reportBtn = "റിപ്പോർട്ട് ചെയ്യുക",
            shieldsActive = "സുരക്ഷ സജീവം", partialCoverage = "ഭാഗിക സുരക്ഷ",
            actionNeeded = "നടപടി ആവശ്യമാണ്", atRisk = "അപകടത്തിൽ", protectionPaused = "താൽക്കാലികമായി നിർത്തി",
            settingsTitle = "ക്രമീകരണങ്ങൾ", languageTitle = "ആപ്പ് ഭാഷ", searchLanguage = "ഭാഷ തിരയുക", closeBtn = "അടയ്ക്കുക",
            callShieldTitle = "കോൾ സുരക്ഷ", safetyToolkitTitle = "സുരക്ഷാ ടൂൾകിറ്റ്", keypadShieldTitle = "കുടുംബ സുരക്ഷ",
            onboardingActionWarning = "നടപടി ആവശ്യമാണ്: ചില പ്രധാന അനുമതികൾ നൽകിയിട്ടില്ല.",
            lightThemeLabel = "ലൈറ്റ് തീം", reducedMotionLabel = "കുറഞ്ഞ ആനിമേഷൻ", elderlyModeLabel = "മുതിർന്നവർ മോഡ്", soundsLabel = "ശബ്ദം",
            tabEmail = "ഇമെയിൽ", tabSettings = "ക്രമീകരണങ്ങൾ",
            blockBtn = "ബ്ലോക്ക്", unblockBtn = "അൺബ്ലോക്ക്", notSpamBtn = "സ്പാം അല്ല"
        )

        AppLanguage.ODIA -> AppStrings(
            language = lang,
            navHome = "ହୋମ୍", navShields = "ସୁରକ୍ଷା", navCheck = "ଯାଞ୍ଚ", navAlerts = "ସତର୍କତା", navFamily = "ପରିବାର",
            callGuardian = "ଅଭିଭାବକଙ୍କୁ କଲ୍", call1930 = "1930 ସହାୟତା",
            goldenRule = "OTP, UPI PIN, ATM PIN କିମ୍ବା ପାସୱାର୍ଡ କାହାକୁ ବି ଦିଅନ୍ତୁ ନାହିଁ।",
            alertThreatTitle = "ଠକେଇ ବିପଦ ଚିହ୍ନଟ",
            doNotActionLabel = "OTP ବା PIN ଦିଅନ୍ତୁ ନାହିଁ ଓ ଅଜଣା ଲିଙ୍କ୍ ଖୋଲନ୍ତୁ ନାହିଁ।",
            reportBtn = "ରିପୋର୍ଟ କରନ୍ତୁ",
            shieldsActive = "ସୁରକ୍ଷା ସକ୍ରିୟ", partialCoverage = "ଆଂଶିକ ସୁରକ୍ଷା",
            actionNeeded = "ପଦକ୍ଷେପ ଆବଶ୍ୟକ", atRisk = "ବିପଦରେ", protectionPaused = "ବନ୍ଦ ଅଛି",
            settingsTitle = "ସେଟିଂସ୍", languageTitle = "ଆପ୍ ଭାଷା", searchLanguage = "ଭାଷା ଖୋଜନ୍ତୁ", closeBtn = "ବନ୍ଦ କରନ୍ତୁ",
            callShieldTitle = "କଲ୍ ସୁରକ୍ଷା", safetyToolkitTitle = "ସୁରକ୍ଷା ଟୁଲକିଟ୍", keypadShieldTitle = "ପରିବାର ସୁରକ୍ଷା",
            onboardingActionWarning = "ପଦକ୍ଷେପ ଆବଶ୍ୟକ: କିଛି ମୁଖ୍ୟ ଅନୁମତି ଦିଆଯାଇନାହିଁ।",
            lightThemeLabel = "ଲାଇଟ୍ ଥିମ୍", reducedMotionLabel = "କମ୍ ଆନିମେସନ୍", elderlyModeLabel = "ବୟସ୍କ ମୋଡ୍", soundsLabel = "ଟଚ୍ ଶବ୍ଦ",
            tabEmail = "ଇମେଲ୍", tabSettings = "ସେଟିଂସ୍",
            blockBtn = "ବ୍ଲକ୍", unblockBtn = "ଅନବ୍ଲକ୍", notSpamBtn = "ସ୍ପାମ୍ ନୁହେଁ"
        )

        AppLanguage.PUNJABI -> AppStrings(
            language = lang,
            navHome = "ਹੋਮ", navShields = "ਸੁਰੱਖਿਆ", navCheck = "ਜਾਂਚ", navAlerts = "ਚੇਤਾਵਨੀ", navFamily = "ਪਰਿਵਾਰ",
            callGuardian = "ਸਰਪ੍ਰਸਤ ਨੂੰ ਕਾਲ", call1930 = "1930 ਮਦਦ",
            goldenRule = "ਕਿਸੇ ਨਾਲ ਵੀ OTP, UPI PIN, ATM PIN ਜਾਂ ਪਾਸਵਰਡ ਸਾਂਝਾ ਨਾ ਕਰੋ।",
            alertThreatTitle = "ਠੱਗੀ ਦਾ ਖ਼ਤਰਾ ਮਿਲਿਆ",
            doNotActionLabel = "OTP ਜਾਂ PIN ਨਾ ਦਿਓ ਅਤੇ ਅਣਜਾਣ ਲਿੰਕ ਨਾ ਖੋਲ੍ਹੋ।",
            reportBtn = "ਰਿਪੋਰਟ ਕਰੋ",
            shieldsActive = "ਸੁਰੱਖਿਆ ਚਾਲੂ", partialCoverage = "ਅੰਸ਼ਕ ਸੁਰੱਖਿਆ",
            actionNeeded = "ਕਾਰਵਾਈ ਲੋੜੀਂਦੀ", atRisk = "ਖ਼ਤਰੇ ਵਿੱਚ", protectionPaused = "ਰੁਕਿਆ ਹੋਇਆ",
            settingsTitle = "ਸੈਟਿੰਗਾਂ", languageTitle = "ਐਪ ਦੀ ਭਾਸ਼ਾ", searchLanguage = "ਭਾਸ਼ਾ ਲੱਭੋ", closeBtn = "ਬੰਦ ਕਰੋ",
            callShieldTitle = "ਕਾਲ ਸੁਰੱਖਿਆ", safetyToolkitTitle = "ਸੁਰੱਖਿਆ ਟੂਲਕਿੱਟ", keypadShieldTitle = "ਪਰਿਵਾਰ ਸੁਰੱਖਿਆ",
            onboardingActionWarning = "ਕਾਰਵਾਈ ਲੋੜੀਂਦੀ: ਕੁਝ ਮੁੱਖ ਸੁਰੱਖਿਆ ਇਜਾਜ਼ਤਾਂ ਬਾਕੀ ਹਨ।",
            lightThemeLabel = "ਲਾਈਟ ਥੀਮ", reducedMotionLabel = "ਘੱਟ ਐਨੀਮੇਸ਼ਨ", elderlyModeLabel = "ਬਜ਼ੁਰਗ ਮੋਡ", soundsLabel = "ਟੈਪ ਆਵਾਜ਼",
            tabEmail = "ਈਮੇਲ", tabSettings = "ਸੈਟਿੰਗਾਂ",
            blockBtn = "ਬਲਾਕ", unblockBtn = "ਅਨਬਲਾਕ", notSpamBtn = "ਸਪੈਮ ਨਹੀਂ"
        )

        AppLanguage.ASSAMESE -> AppStrings(
            language = lang,
            navHome = "হোম", navShields = "সুৰক্ষা", navCheck = "পৰীক্ষা", navAlerts = "সতৰ্কবাণী", navFamily = "পৰিয়াল",
            callGuardian = "অভিভাৱকক কল", call1930 = "1930 সহায়",
            goldenRule = "OTP, UPI PIN, ATM PIN বা পাছৱৰ্ড কাৰো সৈতে শ্বেয়াৰ নকৰিব।",
            alertThreatTitle = "প্ৰতাৰণাৰ বিপদ চিনাক্ত",
            doNotActionLabel = "OTP বা PIN নিদিব আৰু অচিনাকি লিংক নোখোলিব।",
            reportBtn = "ৰিপোৰ্ট কৰক",
            shieldsActive = "সুৰক্ষা সক্ৰিয়", partialCoverage = "আংশিক সুৰক্ষা",
            actionNeeded = "ব্যৱস্থা প্ৰয়োজন", atRisk = "বিপদত", protectionPaused = "বন্ধ আছে",
            settingsTitle = "ছেটিংছ", languageTitle = "এপৰ ভাষা", searchLanguage = "ভাষা বিচাৰক", closeBtn = "বন্ধ কৰক",
            callShieldTitle = "কল সুৰক্ষা", safetyToolkitTitle = "সুৰক্ষা টুলকিট", keypadShieldTitle = "পৰিয়াল সুৰক্ষা",
            onboardingActionWarning = "ব্যৱস্থা প্ৰয়োজন: কিছুমান মূল সুৰক্ষা অনুমতি বাকী আছে।",
            lightThemeLabel = "লাইট থিম", reducedMotionLabel = "কম এনিমেচন", elderlyModeLabel = "জ্যেষ্ঠ মোড", soundsLabel = "টেপ ধ্বনি",
            tabEmail = "ইমেইল", tabSettings = "ছেটিংছ",
            blockBtn = "ব্লক", unblockBtn = "আনব্লক", notSpamBtn = "স্পেম নহয়"
        )

        AppLanguage.MAITHILI -> AppStrings(
            language = lang,
            navHome = "घर", navShields = "सुरक्षा", navCheck = "जाँच", navAlerts = "चेतावनी", navFamily = "परिवार",
            callGuardian = "अभिभावक कॉल", call1930 = "1930 मदद",
            goldenRule = "केकरो संग OTP, UPI PIN, ATM PIN या पासवर्ड साझा नहि करू।",
            alertThreatTitle = "ठगीक खतरा भेटल",
            doNotActionLabel = "OTP वा PIN नहि दिअ आ अज्ञात लिंक नहि खोलू।",
            reportBtn = "रिपोर्ट करू",
            shieldsActive = "सुरक्षा सक्रिय", partialCoverage = "आंशिक सुरक्षा",
            actionNeeded = "कार्रवाई आवश्यक", atRisk = "खतरा मे", protectionPaused = "रुकल अछि",
            settingsTitle = "सेटिंग्स", languageTitle = "ऐप भाषा", searchLanguage = "भाषा खोजू", closeBtn = "बन्द करू",
            callShieldTitle = "कॉल सुरक्षा", safetyToolkitTitle = "सुरक्षा टूलकिट", keypadShieldTitle = "परिवार सुरक्षा",
            onboardingActionWarning = "कार्रवाई आवश्यक: किछु मुख्य सुरक्षा अनुमति बाकी अछि।",
            lightThemeLabel = "लाइट थीम", reducedMotionLabel = "कम एनीमेशन", elderlyModeLabel = "बुजुर्ग मोड", soundsLabel = "टच ध्वनि",
            tabEmail = "ईमेल", tabSettings = "सेटिंग्स",
            blockBtn = "ब्लॉक", unblockBtn = "अनब्लॉक", notSpamBtn = "स्पैम नहि"
        )

        AppLanguage.SANSKRIT -> AppStrings(
            language = lang,
            navHome = "गृहम्", navShields = "रक्षा", navCheck = "परीक्षा", navAlerts = "सूचना", navFamily = "कुटुम्बम्",
            callGuardian = "पालकम् आह्वय", call1930 = "1930 साहाय्यम्",
            goldenRule = "केनापि सह OTP, UPI PIN, ATM PIN अथवा गुप्तशब्दं मा साझीकुरु।",
            alertThreatTitle = "वञ्चनाभयं दृष्टम्",
            doNotActionLabel = "OTP अथवा PIN मा ददातु, अज्ञातलिङ्कं मा उद्घाटयतु।",
            reportBtn = "निवेदयतु",
            shieldsActive = "रक्षा सक्रिया", partialCoverage = "आंशिकरक्षा",
            actionNeeded = "क्रिया आवश्यकी", atRisk = "संकटे", protectionPaused = "स्थगितम्",
            settingsTitle = "विन्यासः", languageTitle = "अनुप्रयोगभाषा", searchLanguage = "भाषां अन्विष्यतु", closeBtn = "पिदधातु",
            callShieldTitle = "दूरवाणी रक्षा", safetyToolkitTitle = "रक्षा साधनानि", keypadShieldTitle = "कुटुम्ब रक्षा",
            onboardingActionWarning = "क्रिया आवश्यकी: काश्चन मुख्य रक्षा अनुमतयः अप्राप्ताः।",
            lightThemeLabel = "प्रकाशः", reducedMotionLabel = "न्यून गतिः", elderlyModeLabel = "वृद्ध मोड", soundsLabel = "स्पर्श ध्वनिः",
            tabEmail = "ईमेलपत्रम्", tabSettings = "विन्यासः",
            blockBtn = "अवरुद्ध्यतु", unblockBtn = "मोचयतु", notSpamBtn = "न स्पैम"
        )

        AppLanguage.NEPALI -> AppStrings(
            language = lang,
            navHome = "होम", navShields = "सुरक्षा", navCheck = "जाँच", navAlerts = "सूचना", navFamily = "परिवार",
            callGuardian = "अभिभावकलाई कल", call1930 = "1930 मद्दत",
            goldenRule = "OTP, UPI PIN, ATM PIN वा पासवर्ड कसैलाई पनि नदिनुहोस्।",
            alertThreatTitle = "ठगीको खतरा फेला पर्यो",
            doNotActionLabel = "OTP वा PIN नदिनुहोस् र अपरिचित लिंक नखोल्नुहोस्।",
            reportBtn = "रिपोर्ट गर्नुहोस्",
            shieldsActive = "सुरक्षा सक्रिय", partialCoverage = "आंशिक सुरक्षा",
            actionNeeded = "कार्य आवश्यक", atRisk = "खतरामा", protectionPaused = "रोकिएको",
            settingsTitle = "सेटिङ", languageTitle = "एपको भाषा", searchLanguage = "भाषा खोज्नुहोस्", closeBtn = "बन्द",
            callShieldTitle = "कल सुरक्षा", safetyToolkitTitle = "सुरक्षा टुलकिट", keypadShieldTitle = "परिवार सुरक्षा",
            onboardingActionWarning = "कार्य आवश्यक: केही मुख्य सुरक्षा अनुमतिहरू बाँकी छन्।",
            lightThemeLabel = "लाइट थिम", reducedMotionLabel = "कम एनिमेसन", elderlyModeLabel = "ज्येष्ठ मोड", soundsLabel = "स्पर्श ध्वनि",
            tabEmail = "इमेल", tabSettings = "सेटिङ",
            blockBtn = "ब्लक", unblockBtn = "अनब्लक", notSpamBtn = "स्प्याम होइन"
        )

        AppLanguage.KONKANI -> AppStrings(
            language = lang,
            navHome = "घर", navShields = "सुरक्षा", navCheck = "तपासणी", navAlerts = "सुचोवणी", navFamily = "कुटुंब",
            callGuardian = "पालकांक कॉल", call1930 = "1930 मदत",
            goldenRule = "कोणाकच OTP, UPI PIN, ATM PIN वा पासवर्ड दिवं नाकात.",
            alertThreatTitle = "फसवणुकीचो धोको मेळ्ळो",
            doNotActionLabel = "OTP वा PIN दिवं नाकात आनी अनोळखी लिंक उगडूं नाकात.",
            reportBtn = "तक्रार करात",
            shieldsActive = "सुरक्षा सुरू", partialCoverage = "आंशिक सुरक्षा",
            actionNeeded = "कृती गरजेची", atRisk = "धोक्यांत", protectionPaused = "थांबयिल्लें",
            settingsTitle = "सेटिंग्ज", languageTitle = "अॅप भास", searchLanguage = "भास सोदात", closeBtn = "बंद",
            callShieldTitle = "कॉल सुरक्षा", safetyToolkitTitle = "सुरक्षा टूलकिट", keypadShieldTitle = "कुटुंब सुरक्षा",
            onboardingActionWarning = "कृती गरजेची: कांय मुख्य सुरक्षा परवानग्यो उरल्यात.",
            lightThemeLabel = "लाईट थीम", reducedMotionLabel = "कमी अ‍ॅनिमेशन", elderlyModeLabel = "ज्येष्ठ मोड", soundsLabel = "टच आवाज",
            tabEmail = "ईमेल", tabSettings = "सेटिंग्ज",
            blockBtn = "ब्लॉक", unblockBtn = "अनब्लॉक", notSpamBtn = "स्पॅम न्हय"
        )

        AppLanguage.SINDHI -> AppStrings(
            language = lang,
            navHome = "گھر", navShields = "حفاظت", navCheck = "چڪاس", navAlerts = "خبردار", navFamily = "خاندان",
            callGuardian = "سرپرست کي ڪال", call1930 = "1930 مدد",
            goldenRule = "ڪنهن سان به OTP، UPI PIN، ATM PIN يا پاسورڊ شيئر نه ڪريو.",
            alertThreatTitle = "فراڊ جو خطرو لڌو ويو",
            doNotActionLabel = "OTP يا PIN نه ڏيو ۽ اڻڄاتل لنڪ نه کوليو.",
            reportBtn = "رپورٽ ڪريو",
            shieldsActive = "حفاظت فعال", partialCoverage = "جزوي حفاظت",
            actionNeeded = "ڪارروائي ضروري", atRisk = "خطري ۾", protectionPaused = "رڪيل",
            settingsTitle = "سيٽنگز", languageTitle = "ايپ جي ٻولي", searchLanguage = "ٻولي ڳوليو", closeBtn = "بند ڪريو",
            callShieldTitle = "ڪال حفاظت", safetyToolkitTitle = "حفاظت ٽول کٽ", keypadShieldTitle = "خانداني حفاظت",
            onboardingActionWarning = "ڪارروائي ضروري: ڪجهه اهم حفاظتي اجازتون باقي آهن.",
            lightThemeLabel = "لائٽ ٿيم", reducedMotionLabel = "گھٽ اينيميشن", elderlyModeLabel = "وڏي عمر موڊ", soundsLabel = "ٽچ آواز",
            tabEmail = "اي ميل", tabSettings = "سيٽنگز",
            blockBtn = "بلاڪ", unblockBtn = "ان بلاڪ", notSpamBtn = "اسپام نه"
        )

        AppLanguage.DOGRI -> AppStrings(
            language = lang,
            navHome = "घर", navShields = "सुरक्षा", navCheck = "जांच", navAlerts = "चेतावनी", navFamily = "परिवार",
            callGuardian = "अभिभावक कॉल", call1930 = "1930 मदद",
            goldenRule = "कुसै कन्नै बी OTP, UPI PIN, ATM PIN या पासवर्ड साझा नेईं करो।",
            alertThreatTitle = "ठगी दा खतरा लब्भेआ",
            doNotActionLabel = "OTP या PIN नेईं देओ ते अनजान लिंक नेईं खोल्लो।",
            reportBtn = "रिपोर्ट करो",
            shieldsActive = "सुरक्षा चालू", partialCoverage = "आंशिक सुरक्षा",
            actionNeeded = "कदम जरूरी", atRisk = "खतरे च", protectionPaused = "रोकेआ",
            settingsTitle = "सेटिंग", languageTitle = "ऐप भाषा", searchLanguage = "भाषा टोल्लो", closeBtn = "बंद",
            callShieldTitle = "कॉल सुरक्षा", safetyToolkitTitle = "सुरक्षा टूलकिट", keypadShieldTitle = "परिवार सुरक्षा",
            onboardingActionWarning = "कदम जरूरी: किश मुख्य सुरक्षा इजाजतां बाकी न।",
            lightThemeLabel = "लाइट थीम", reducedMotionLabel = "घट्ट एनीमेशन", elderlyModeLabel = "बजुर्ग मोड", soundsLabel = "टच अवाज",
            tabEmail = "ईमेल", tabSettings = "सेटिंग",
            blockBtn = "ब्लॉक", unblockBtn = "अनब्लॉक", notSpamBtn = "स्पैम नेईं"
        )

        AppLanguage.MANIPURI -> AppStrings(
            language = lang,
            navHome = "ꯌꯨꯝ", navShields = "ꯉꯥꯛꯊꯣꯛ", navCheck = "ꯌꯦꯡꯁꯤꯟ", navAlerts = "ꯆꯦꯛꯁꯤꯟ", navFamily = "ꯏꯃꯨꯡ",
            callGuardian = "ꯒꯥꯔꯗꯤꯌꯥꯟ ꯀꯣꯜ", call1930 = "1930 ꯃꯇꯦꯡ",
            goldenRule = "ꯀꯅꯥꯒꯥꯁꯨ OTP, UPI PIN, ATM PIN ꯅꯠꯇ꯭ꯔꯒꯥ ꯄꯥꯁꯋꯔꯗ ꯁꯦꯌꯥꯔ ꯇꯧꯒꯅꯨ꯫",
            alertThreatTitle = "ꯐ꯭ꯔꯣꯗ ꯈꯨꯗꯣꯡꯊꯤꯕꯥ ꯐꯪꯂꯦ",
            doNotActionLabel = "OTP ꯅꯠꯇ꯭ꯔꯒꯥ PIN ꯄꯤꯒꯅꯨ, ꯈꯪꯗꯕꯥ ꯂꯤꯡꯛ ꯍꯥꯡꯗꯣꯛꯀꯅꯨ꯫",
            reportBtn = "ꯔꯤꯄꯣꯔꯠ ꯇꯧ",
            shieldsActive = "ꯉꯥꯛꯊꯣꯛ ꯆꯠꯂꯤ", partialCoverage = "ꯁꯔꯨꯛ ꯈꯔꯥ",
            actionNeeded = "ꯊꯕꯛ ꯃꯊꯧ ꯇꯥꯏ", atRisk = "ꯈꯨꯗꯣꯡꯊꯤꯕꯥ", protectionPaused = "ꯂꯦꯞꯄꯥ",
            settingsTitle = "ꯁꯦꯇꯤꯡ", languageTitle = "ꯂꯣꯟ", searchLanguage = "ꯂꯣꯟ ꯊꯤ", closeBtn = "ꯊꯤꯡ",
            callShieldTitle = "ꯀꯣꯜ ꯉꯥꯛꯊꯣꯛ", safetyToolkitTitle = "ꯉꯥꯛꯊꯣꯛ ꯇꯨꯜꯀꯤꯠ", keypadShieldTitle = "ꯏꯃꯨꯡ ꯉꯥꯛꯊꯣꯛ",
            onboardingActionWarning = "ꯊꯕꯛ ꯃꯊꯧ ꯇꯥꯏ: ꯃꯔꯨꯑꯣꯏꯕꯥ ꯑꯌꯥꯕꯥ ꯈꯔꯥ ꯋꯥꯠꯂꯤ꯫",
            lightThemeLabel = "ꯂꯥꯏꯠ ꯊꯤꯝ", reducedMotionLabel = "ꯑꯦꯅꯤꯃꯦꯁꯟ ꯍꯟꯊꯍꯟ", elderlyModeLabel = "ꯑꯍꯜ ꯃꯣꯗ", soundsLabel = "ꯈꯣꯟꯖꯦꯜ",
            tabEmail = "ꯏꯃꯦꯜ", tabSettings = "ꯁꯦꯇꯤꯡ",
            blockBtn = "ꯕ꯭ꯂꯣꯛ", unblockBtn = "ꯑꯟꯕ꯭ꯂꯣꯛ", notSpamBtn = "ꯁ꯭ꯄꯦꯝ ꯅꯠꯇꯦ"
        )

        AppLanguage.BODO -> AppStrings(
            language = lang,
            navHome = "न'", navShields = "रैखा", navCheck = "नायनाय", navAlerts = "सांग्रां", navFamily = "नखर",
            callGuardian = "गार्जियन कल", call1930 = "1930 मदद",
            goldenRule = "रावजोंबो OTP, UPI PIN, ATM PIN एबा पासवर्ड शेयार खालामनाङा।",
            alertThreatTitle = "थगायनायनि खैफोद मोनबाय",
            doNotActionLabel = "OTP एबा PIN होनो नाङा आरो मिथिगैया लिंक खेवनो नाङा।",
            reportBtn = "रिपोर्ट खालाम",
            shieldsActive = "रैखा सोलिगासिनो", partialCoverage = "खावसे रैखा",
            actionNeeded = "हाबा गोनां", atRisk = "खैफोदाव", protectionPaused = "बन्द",
            settingsTitle = "सेटिं", languageTitle = "राव", searchLanguage = "राव नागिर", closeBtn = "बन्द",
            callShieldTitle = "कल रैखा", safetyToolkitTitle = "रैखा टुलकिट", keypadShieldTitle = "नखर रैखा",
            onboardingActionWarning = "हाबा गोनां: खायसे गाहाय रैखा गनायथि मोनाखै।",
            lightThemeLabel = "लाइट थिम", reducedMotionLabel = "खम एनिमेसन", elderlyModeLabel = "बोराइ मड", soundsLabel = "टच सोदोब",
            tabEmail = "इमेल", tabSettings = "सेटिं",
            blockBtn = "ब्लक", unblockBtn = "आनब्लक", notSpamBtn = "स्पैम नङा"
        )

        AppLanguage.SANTHALI -> AppStrings(
            language = lang,
            navHome = "ᱚᱲᱟᱜ", navShields = "ᱨᱩᱠᱷᱤᱭᱟᱹ", navCheck = "ᱧᱮᱞ", navAlerts = "ᱪᱮᱛᱟᱣ", navFamily = "ᱜᱷᱟᱨᱚᱸᱡᱽ",
            callGuardian = "ᱜᱟᱨᱰᱤᱭᱟᱱ ᱠᱚᱞ", call1930 = "1930 ᱜᱚᱲᱚ",
            goldenRule = "ᱚᱠᱚᱭ ᱥᱟᱶ ᱦᱚᱸ OTP, UPI PIN, ATM PIN ᱟᱨ ᱯᱟᱥᱣᱚᱨᱰ ᱟᱞᱚᱢ ᱦᱟᱹᱴᱤᱧᱟ।",
            alertThreatTitle = "ᱴᱷᱚᱠ ᱵᱚᱛᱚᱨ ᱧᱟᱢ ᱮᱱᱟ",
            doNotActionLabel = "OTP ᱥᱮ PIN ᱟᱞᱚᱢ ᱮᱢᱟ, ᱵᱟᱝ ᱵᱟᱰᱟᱭ ᱞᱤᱝᱠ ᱟᱞᱚᱢ ᱡᱷᱤᱡᱟ।",
            reportBtn = "ᱨᱤᱯᱳᱨᱴ",
            shieldsActive = "ᱨᱩᱠᱷᱤᱭᱟᱹ ᱪᱟᱹᱞᱩ", partialCoverage = "ᱟᱫᱷᱟ ᱨᱩᱠᱷᱤᱭᱟᱹ",
            actionNeeded = "ᱠᱟᱹᱢᱤ ᱞᱟᱹᱠᱛᱤ", atRisk = "ᱵᱚᱛᱚᱨ ᱨᱮ", protectionPaused = "ᱛᱤᱸᱜᱩ",
            settingsTitle = "ᱥᱮᱴᱤᱝ", languageTitle = "ᱯᱟᱹᱨᱥᱤ", searchLanguage = "ᱯᱟᱹᱨᱥᱤ ᱥᱮᱸᱫᱽᱨᱟ", closeBtn = "ᱵᱚᱸᱫᱽ",
            callShieldTitle = "ᱠᱚᱞ ᱨᱩᱠᱷᱤᱭᱟᱹ", safetyToolkitTitle = "ᱨᱩᱠᱷᱤᱭᱟᱹ ᱴᱩᱞᱠᱤᱴ", keypadShieldTitle = "ᱜᱷᱟᱨᱚᱸᱡᱽ ᱨᱩᱠᱷᱤᱭᱟᱹ",
            onboardingActionWarning = "ᱠᱟᱹᱢᱤ ᱞᱟᱹᱠᱛᱤ: ᱛᱤᱱᱟᱹᱜ ᱜᱟᱱ ᱢᱩᱬ ᱨᱩᱠᱷᱤᱭᱟᱹ ᱟᱸᱜᱚᱪ ᱵᱟᱹᱠᱤ ᱜᱮᱭᱟ।",
            lightThemeLabel = "ᱞᱟᱭᱤᱴ ᱛᱷᱤᱢ", reducedMotionLabel = "ᱠᱚᱢ ᱮᱱᱤᱢᱮᱥᱚᱱ", elderlyModeLabel = "ᱦᱟᱲᱟᱢ ᱢᱳᱰ", soundsLabel = "ᱥᱟᱰᱮ",
            tabEmail = "ᱤᱢᱮᱞ", tabSettings = "ᱥᱮᱴᱤᱝ",
            blockBtn = "ᱵᱽᱞᱚᱠ", unblockBtn = "ᱟᱱᱵᱽᱞᱚᱠ", notSpamBtn = "ᱥᱯᱮᱢ ᱵᱟᱝ"
        )

        AppLanguage.KASHMIRI -> AppStrings(
            language = lang,
            navHome = "گھر", navShields = "حفاظت", navCheck = "جانچ", navAlerts = "انتباہ", navFamily = "خاندان",
            callGuardian = "سرپرست کال", call1930 = "1930 مدد",
            goldenRule = "کٲنسہِ سٟتؠ مَہ کٔرِو OTP، UPI PIN، ATM PIN یا پاسورڈ شیئر۔",
            alertThreatTitle = "دھوکہ دہی ہُنٛد خطرہ مِلو",
            doNotActionLabel = "OTP یا PIN مَہ دِیو تہٕ نامعلوم لنک مَہ کھوٗلِو۔",
            reportBtn = "رپورٹ کٔرِو",
            shieldsActive = "حفاظت فعال", partialCoverage = "جزوی حفاظت",
            actionNeeded = "کارروائی ضروری", atRisk = "خطرَس منٛز", protectionPaused = "رُکومُت",
            settingsTitle = "سیٹنگز", languageTitle = "ایپ زَبان", searchLanguage = "زَبان ژھانڈِو", closeBtn = "بند",
            callShieldTitle = "کال حفاظت", safetyToolkitTitle = "حفاظت ٹول کٹ", keypadShieldTitle = "خاندان حفاظت",
            onboardingActionWarning = "کارروائی ضروری: کینٛہہ اہم حفاظتی اجازتہٕ چھِ باقی۔",
            lightThemeLabel = "لائٹ تھیم", reducedMotionLabel = "کم اینیمیشن", elderlyModeLabel = "بزرگ موڈ", soundsLabel = "آواز",
            tabEmail = "ای میل", tabSettings = "سیٹنگز",
            blockBtn = "بلاک", unblockBtn = "ان بلاک", notSpamBtn = "اسپام نَہ"
        )
    }
}
