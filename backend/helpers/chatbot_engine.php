<?php
/**
 * Deterministic Multilingual Rule-Based Chatbot Engine
 * Quizora 2.0 Backend
 * Supported Languages: English (en), Hindi (hi), Marathi (mr)
 */

declare(strict_types=1);

require_once __DIR__ . '/../config/database.php';

class ChatbotEngine {

    public const LANG_EN = 'en';
    public const LANG_HI = 'hi';
    public const LANG_MR = 'mr';

    /**
     * Categories metadata
     */
    public static function getCategories(string $lang = self::LANG_EN): array {
        $labels = [
            'login_otp' => [
                'en' => 'Login & OTP',
                'hi' => 'लॉगिन और ओटीपी',
                'mr' => 'लॉगिन आणि ओटीपी',
                'icon' => 'ic_key'
            ],
            'assessments' => [
                'en' => 'Assessments & Exams',
                'hi' => 'परीक्षा और टेस्ट',
                'mr' => 'परीक्षा आणि टेस्ट्स',
                'icon' => 'ic_quiz'
            ],
            'results' => [
                'en' => 'Results & Rankings',
                'hi' => 'परिणाम और रैंकिंग',
                'mr' => 'निकाल आणि रँकिंग',
                'icon' => 'ic_history'
            ],
            'account_profile' => [
                'en' => 'Account & Profile',
                'hi' => 'खाता और प्रोफाइल',
                'mr' => 'खाते आणि प्रोफाइल',
                'icon' => 'ic_person'
            ],
            'technical' => [
                'en' => 'App & Technical Issues',
                'hi' => 'तकनीकी समस्याएं',
                'mr' => 'तांत्रिक समस्या',
                'icon' => 'ic_settings'
            ],
            'other' => [
                'en' => 'Other Problems',
                'hi' => 'अन्य समस्याएं',
                'mr' => 'इतर समस्या',
                'icon' => 'ic_help'
            ]
        ];

        $result = [];
        foreach ($labels as $key => $info) {
            $result[] = [
                'key' => $key,
                'name' => $info[$lang] ?? $info['en'],
                'icon' => $info['icon']
            ];
        }
        return $result;
    }

    /**
     * Knowledge catalog with multilingual steps and keywords
     */
    public static function getProblemCatalog(): array {
        return [
            'otp_not_received' => [
                'category' => 'login_otp',
                'title' => [
                    'en' => 'OTP Not Received',
                    'hi' => 'ओटीपी प्राप्त नहीं हुआ',
                    'mr' => 'ओटीपी आला नाही'
                ],
                'summary' => [
                    'en' => 'Troubleshooting guide for missing or delayed OTP verification codes during registration or password reset.',
                    'hi' => 'पंजीकरण या पासवर्ड रीसेट के दौरान ओटीपी कोड न मिलने की समस्या का समाधान।',
                    'mr' => 'नोंदणी किंवा पासवर्ड रीसेट करताना ओटीपी न मिळाल्यास उपायांची मार्गदर्शिका.'
                ],
                'steps' => [
                    'en' => [
                        'Verify your registered email address shown on the screen.',
                        'Check your Spam, Junk, and Promotions folders in your email inbox.',
                        'Quizora enforces an OTP resend cooldown. Wait for the on-screen countdown timer to finish before tapping Resend.',
                        'Ensure your mobile device has active cellular or Wi-Fi data connectivity.'
                    ],
                    'hi' => [
                        'स्क्रीन पर दिख रहे अपने पंजीकृत ईमेल पते की पुष्टि करें।',
                        'अपने ईमेल इनबॉक्स के स्पैम (Spam), जंक (Junk) और प्रमोशन्स फोल्डर की जांच करें।',
                        'क्विज़ोरा में ओटीपी दोबारा भेजने का कूलडाउन समय होता है। दोबारा भेजने से पहले टाइमर पूरा होने की प्रतीक्षा करें।',
                        'सुनिश्चित करें कि आपके मोबाइल में इंटरनेट या वाई-फाई चालू है।'
                    ],
                    'mr' => [
                        'स्क्रीनवर दाखवलेला तुमचा नोंदणीकृत ईमेल पत्ता तपासा.',
                        'तुमच्या ईमेलमधील स्पॅम (Spam) किंवा जंक (Junk) फोल्डर तपासा.',
                        'Quizora मध्ये ओटीपी पुन्हा पाठवण्यासाठी कूलडाउन वेळ असते. टाइमर पूर्ण होण्याची प्रतीक्षा करा.',
                        'तुमच्या मोबाईलमध्ये इंटरनेट किंवा वाय-फाय चालू असल्याची खात्री करा.'
                    ]
                ],
                'aliases' => [
                    'otp not received', 'otp missing', 'verification code', 'did not receive otp', 'no code', 'otp problem',
                    'otp नहीं आया', 'ओटीपी नहीं मिला', 'ओटीपी कोड', 'ओटीपी समस्या',
                    'otp आला नाही', 'ओटीपी मिळाला नाही', 'ओटीपी येत नाही', 'कोड आला नाही',
                    'otp ala nahi', 'otp yet nahi', 'code ala nahi', 'otp nahi aya', 'otp bhetla nahi'
                ],
                'screenshot_path' => 'screenshots/guide_otp_verification.png',
                'screenshot_caption' => [
                    'en' => 'OTP Verification and countdown timer screen',
                    'hi' => 'ओटीपी सत्यापन और काउंटडाउन टाइमर स्क्रीन',
                    'mr' => 'ओटीपी पडताळणी आणि टाइमर स्क्रीन'
                ],
                'screenshot_alt' => [
                    'en' => 'Quizora OTP verification screen with countdown timer and resend button',
                    'hi' => 'क्विज़ोरा ओटीपी सत्यापन स्क्रीन',
                    'mr' => 'Quizora ओटीपी पडताळणी स्क्रीन'
                ]
            ],
            'login_failed' => [
                'category' => 'login_otp',
                'title' => [
                    'en' => 'Login Failed / Invalid Credentials',
                    'hi' => 'लॉगिन विफल / गलत क्रेडेंशियल्स',
                    'mr' => 'लॉगिन अयशस्वी / चुकीची माहिती'
                ],
                'summary' => [
                    'en' => 'Guidance for login rejections, pending approvals, and password recovery.',
                    'hi' => 'लॉगिन विफलता, लंबित अनुमोदन और पासवर्ड रिकवरी के लिए निर्देश।',
                    'mr' => 'लॉगिन समस्या, प्रलंबित मंजुरी आणि पासवर्ड पुनर्प्राप्ती.'
                ],
                'steps' => [
                    'en' => [
                        'Confirm your registered email and password. Passwords are case-sensitive.',
                        'If you recently registered, check your approval status. New student accounts require institutional administrator approval.',
                        'If you forgot your password, tap Forgot Password on the login screen to reset it securely using OTP.',
                        'If your account is deactivated or rejected, contact your college administrator.'
                    ],
                    'hi' => [
                        'अपना ईमेल और पासवर्ड दोबारा जांचें। पासवर्ड केस-सेंसिटिव होते हैं।',
                        'यदि आपने हाल ही में पंजीकरण किया है, तो अपना अनुमोदन स्थिति देखें। नए खातों को एडमिन अनुमोदन आवश्यक है।',
                        'यदि पासवर्ड भूल गए हैं, तो लॉगिन स्क्रीन पर Forgot Password दबाकर ओटीपी से रीसेट करें।',
                        'यदि खाता निष्क्रिय है, तो संस्थान प्रशासक से संपर्क करें।'
                    ],
                    'mr' => [
                        'तुमचा नोंदणीकृत ईमेल आणि पासवर्ड काळजीपूर्वक तपासा.',
                        'नवीन नोंदणी केली असल्यास, प्रशासकीय मंजुरीची वाट पहा (Approval Pending).',
                        'पासवर्ड विसरला असल्यास, लॉगिन स्क्रीनवरील Forgot Password वर टॅप करून नवीन पासवर्ड तयार करा.',
                        'खाते निष्क्रिय केले असल्यास कॉलेज प्रशासनाशी संपर्क साधा.'
                    ]
                ],
                'aliases' => [
                    'cannot login', 'login failed', 'unable to login', 'cant sign in', 'login error',
                    'लॉगिन नहीं हो रहा', 'लॉगिन समस्या', 'साइन इन नहीं हो रहा',
                    'लॉगिन होत नाही', 'लॉगिन अडचण', 'साइन इन होत नाही',
                    'login hot nahi', 'login nahi ho raha', 'login problem', 'cant login'
                ]
            ],
            'exam_not_opening' => [
                'category' => 'assessments',
                'title' => [
                    'en' => 'Assessment Not Opening / Cannot Start',
                    'hi' => 'परीक्षा शुरू नहीं हो रही / ओपन नहीं हो रही',
                    'mr' => 'परीक्षा सुरू होत नाही / उघडत नाही'
                ],
                'summary' => [
                    'en' => 'Troubleshooting scheduled assessment windows, eligibility, and device readiness.',
                    'hi' => 'निर्धारित परीक्षा विंडो, पात्रता और परीक्षा शुरू करने के निर्देश।',
                    'mr' => 'परीक्षेची वेळ, पात्रता आणि चाचणी सुरू करण्याचे नियम.'
                ],
                'steps' => [
                    'en' => [
                        'Go to the Assessments tab on the bottom navigation bar and inspect the Available Tests list.',
                        'Check the scheduled start time. Early test starts before the exact start time are strictly blocked.',
                        'Verify if the test window has already closed. Closed tests cannot be taken.',
                        'Ensure you have not already submitted or timed out this assessment (Quizora enforces a single-attempt rule).'
                    ],
                    'hi' => [
                        'नीचे दिए गए नेविगेशन बार में Assessments टैब पर जाएं और Available Tests देखें।',
                        'परीक्षा का निर्धारित समय जांचें। समय से पहले परीक्षा शुरू नहीं हो सकती।',
                        'देखें कि परीक्षा का समय समाप्त तो नहीं हो गया है।',
                        'जांचें कि आपने पहले ही यह परीक्षा सबमिट तो नहीं कर दी है (केवल एक प्रयास की अनुमति है)।'
                    ],
                    'mr' => [
                        'खालील नेव्हिगेशन बारमधील Assessments टॅबवर जाऊन Available Tests तपासा.',
                        'परीक्षेची नियोजित वेळ तपासा. वेळेपूर्वी परीक्षा सुरू करता येत नाही.',
                        'परीक्षेची वेळ संपली आहे का ते तपासा.',
                        'तुम्ही आधीच परीक्षा सबमिट केली आहे का ते तपासा (फक्त एकाच प्रयत्नाची परवानगी असते).'
                    ]
                ],
                'aliases' => [
                    'exam not opening', 'test not starting', 'cannot start exam', 'start button disabled', 'test missing',
                    'परीक्षा शुरू नहीं हो रही', 'टेस्ट ओपन नहीं हो रहा', 'एग्जाम नहीं आ रहा',
                    'परीक्षा सुरू होत नाही', 'एक्झाम उघडत नाही', 'टेस्ट सुरू होत नाही', 'पेपर दिसत नाही',
                    'exam start hot nahi', 'test start hot nahi', 'paper suru hot nahi', 'exam open hot nahi'
                ],
                'screenshot_path' => 'screenshots/guide_available_tests.png',
                'screenshot_caption' => [
                    'en' => 'Assessments list with Available Tests and schedule timings',
                    'hi' => 'परीक्षा सूची और समय सारिणी',
                    'mr' => 'उपलब्ध परीक्षा आणि वेळापत्रक'
                ],
                'screenshot_alt' => [
                    'en' => 'Quizora Assessments tab showing Available Tests list and schedule',
                    'hi' => 'क्विज़ोरा उपलब्ध परीक्षा सूची',
                    'mr' => 'Quizora उपलब्ध परीक्षा यादी'
                ]
            ],
            'network_disconnect' => [
                'category' => 'assessments',
                'title' => [
                    'en' => 'Network Disconnected During Exam',
                    'hi' => 'परीक्षा के दौरान नेटवर्क कट गया',
                    'mr' => 'परीक्षेदरम्यान इंटरनेट किंवा नेटवर्क बंद पडले'
                ],
                'summary' => [
                    'en' => 'How answers are autosaved and how to resume an active test attempt.',
                    'hi' => 'उत्तर स्वतः कैसे सुरक्षित होते हैं और परीक्षा दोबारा कैसे शुरू करें।',
                    'mr' => 'उत्तरे आपोआप कशी सेव्ह होतात आणि परीक्षा पुन्हा कशी सुरू करावी.'
                ],
                'steps' => [
                    'en' => [
                        'Do not panic. Quizora automatically saves each answer to the server immediately upon selection.',
                        'Do not clear app data. Reconnect to Wi-Fi or cellular network immediately.',
                        'Return to Assessments > Available Tests and tap Resume Test before your server deadline expires.',
                        'Server countdown continues while disconnected. Reconnect quickly to complete remaining questions.'
                    ],
                    'hi' => [
                        'घबराएं नहीं। क्विज़ोरा आपके प्रत्येक उत्तर को चुनते ही सर्वर पर तुरंत सेव करता है।',
                        'ऐप डेटा क्लियर न करें। तुरंत वाई-फाई या मोबाइल इंटरनेट से कनेक्ट करें।',
                        'Assessments > Available Tests पर जाएं और सर्वर समय समाप्त होने से पहले Resume Test दबाएं।',
                        'सर्वर टाइमर बैकग्राउंड में चालू रहता है, इसलिए तुरंत पुनः कनेक्ट करें।'
                    ],
                    'mr' => [
                        'काळजी करू नका. Quizora प्रत्येक पर्यायाची निवड करताच उत्तर त्वरित सर्व्हरवर सेव्ह करते.',
                        'अ‍ॅप डेटा डिलीट करू नका. त्वरित इंटरनेट किंवा वाय-फाय पुन्हा कनेक्ट करा.',
                        'Assessments टॅबवर जाऊन Resume Test वर टॅप करा.',
                        'सर्व्हरवरील टाइमर चालू राहतो, त्यामुळे शक्य तितक्या लवकर पुन्हा जॉइन करा.'
                    ]
                ],
                'aliases' => [
                    'network disconnected', 'wifi dropped', 'offline during test', 'internet lost', 'answers saving',
                    'इंटरनेट बंद हो गया', 'नेटवर्क चला गया', 'परीक्षा के बीच नेट बंद',
                    'इंटरनेट गेले', 'नेटवर्क गेले', 'वायफाय बंद पडले', 'नेट डिस्कनेक्ट झाले',
                    'internet band jhale', 'net geley', 'network problem', 'wifi disconnect'
                ]
            ],
            'result_pending' => [
                'category' => 'results',
                'title' => [
                    'en' => 'Results Pending Release / Score Not Visible',
                    'hi' => 'रिजल्ट पेंडिंग / स्कोर दिखाई नहीं दे रहा',
                    'mr' => 'निकाल प्रलंबित / गुण दिसत नाहीत'
                ],
                'summary' => [
                    'en' => 'Understanding results publication policies and question reviews.',
                    'hi' => 'परीक्षा परिणाम प्रकाशन और समीक्षा से संबंधित जानकारी।',
                    'mr' => 'निकाल जाहीर होण्याचे नियम आणि उत्तरपत्रिका तपासणी.'
                ],
                'steps' => [
                    'en' => [
                        'If the test was configured for Manual Evaluation, scores and correct answers remain hidden until your Administrator publishes them.',
                        'Your test status will show "Results Pending Release" under My Results.',
                        'Once the administrator officially reviews and releases the test, you will receive an in-app notification.',
                        'After release, tap the test in My Results to view your score, rank, and question-by-question review.'
                    ],
                    'hi' => [
                        'यदि परीक्षा का परिणाम मोड "Manual" है, तो एडमिन द्वारा प्रकाशित किए जाने तक अंक गोपनीय रहते हैं।',
                        'My Results टैब में टेस्ट का स्टेटस "Results Pending Release" दिखेगा।',
                        'एडमिन द्वारा परिणाम जारी करते ही आपको इन-ऐप नोटिफिकेशन प्राप्त होगा।',
                        'परिणाम जारी होने के बाद, My Results में जाकर अपना स्कोर और प्रश्न समीक्षा देख सकते हैं।'
                    ],
                    'mr' => [
                        'जर परीक्षेचा निकाल मोड Manual असेल, तर प्रशासक निकाल प्रसिद्ध करेपर्यंत गुण लपवून ठेवले जातात.',
                        'My Results टॅबमध्ये परीक्षेच्या समोर "Results Pending Release" असे दिसेल.',
                        'प्रशासकांनी निकाल प्रसिद्ध करताच तुम्हाला नोटिफिकेशन येईल.',
                        'त्यानंतर तुम्ही My Results मध्ये जाऊन तुमचे गुण, रँक आणि उत्तरपत्रिका तपासू शकता.'
                    ]
                ],
                'aliases' => [
                    'result pending', 'score not visible', 'marks not showing', 'result not published', 'when result',
                    'रिजल्ट नहीं दिख रहा', 'मार्क्स नहीं दिख रहे', 'रिजल्ट पेंडिंग', 'नंबर कब आएंगे',
                    'निकाल दिसत नाही', 'गुण दिसत नाहीत', 'रिझल्ट पेंडिंग', 'गुण कधी दिसणार',
                    'result disat nahi', 'marks disat nahit', 'result pending', 'result kadhi lagnar', 'marks problem'
                ],
                'screenshot_path' => 'screenshots/guide_results_pending.png',
                'screenshot_caption' => [
                    'en' => 'My Results tab showing Results Pending Release badge',
                    'hi' => 'My Results टैब में रिजल्ट पेंडिंग स्थिति',
                    'mr' => 'निकाल प्रलंबित स्थिती'
                ],
                'screenshot_alt' => [
                    'en' => 'Quizora My Results showing test awaiting evaluation release',
                    'hi' => 'क्विज़ोरा रिजल्ट पेंडिंग स्क्रीन',
                    'mr' => 'Quizora निकाल प्रलंबित स्क्रीन'
                ]
            ],
            'profile_update' => [
                'category' => 'account_profile',
                'title' => [
                    'en' => 'How to Change Personal Details or Class',
                    'hi' => 'व्यक्तिगत जानकारी या क्लास कैसे बदलें',
                    'mr' => 'वैयक्तिक माहिती किंवा वर्ग कसा बदलावा'
                ],
                'summary' => [
                    'en' => 'Procedures for updating email with OTP or submitting profile change requests for admin approval.',
                    'hi' => 'ओटीपी द्वारा ईमेल बदलने या एडमिन अनुमोदन के लिए अनुरोध भेजने की प्रक्रिया।',
                    'mr' => 'ईमेल बदलणे आणि नाव किंवा वर्ग बदलण्यासाठी प्रशासकाकडे विनंती पाठवणे.'
                ],
                'steps' => [
                    'en' => [
                        'To change your Primary Email: Open Profile > Edit Profile, tap Change Email, and verify your new email with OTP.',
                        'To change your Name, Class/Batch, or Location: Open Edit Profile, enter the requested changes, and tap Submit Request.',
                        'For institutional security, direct edits to academic records require Administrator approval.',
                        'Track the review status of your submission anytime under Profile > My Requests.'
                    ],
                    'hi' => [
                        'ईमेल बदलने के लिए: Profile > Edit Profile > Change Email पर जाएं और नए ईमेल पर आया ओटीपी दर्ज करें।',
                        'नाम, क्लास या स्थान बदलने के लिए: आवश्यक विवरण दर्ज करके Submit Request दबाएं।',
                        'सुरक्षा कारणों से शैक्षणिक विवरण बदलने के लिए एडमिन की मंजूरी जरूरी होती है।',
                        'अनुरोध की स्थिति देखने के लिए Profile > My Requests पर जाएं।'
                    ],
                    'mr' => [
                        'ईमेल बदलण्यासाठी: Profile > Edit Profile > Change Email वर जा आणि नवीन ईमेलवरील ओटीपी प्रविष्ट करा.',
                        'नाव, वर्ग किंवा पत्ता बदलण्यासाठी: माहिती भरून Submit Request वर टॅप करा.',
                        'शैक्षणिक माहिती थेट बदलता येत नाही; यासाठी कॉलेज प्रशासनाची मंजुरी आवश्यक असते.',
                        'तुमच्या अर्जाची स्थिती तपासण्यासाठी Profile > My Requests पहा.'
                    ]
                ],
                'aliases' => [
                    'change profile', 'update name', 'change class', 'change mobile', 'profile request', 'edit profile',
                    'प्रोफाइल बदलना है', 'नाम कैसे बदलें', 'क्लास बदलनी है', 'मोबाइल नंबर अपडेट',
                    'प्रोफाइल बदलायची आहे', 'नाव कसे बदलावे', 'वर्ग बदलायचा आहे', 'मोबाईल नंबर बदल',
                    'profile update hot nahi', 'nav badlayche ahe', 'varg badlaycha ahe', 'class change', 'profile change'
                ],
                'screenshot_path' => 'screenshots/guide_profile_request.png',
                'screenshot_caption' => [
                    'en' => 'Edit Profile screen showing Change Email and Submit Request',
                    'hi' => 'प्रोफाइल एडिट और अनुरोध सबमिट स्क्रीन',
                    'mr' => 'माहिती बदलणे आणि विनंती पाठवणे स्क्रीन'
                ],
                'screenshot_alt' => [
                    'en' => 'Quizora Profile Change Request form with institutional approval notice',
                    'hi' => 'क्विज़ोरा प्रोफाइल अनुरोध फॉर्म',
                    'mr' => 'Quizora प्रोफाइल बदल विनंती अर्ज'
                ]
            ],
            'app_crash' => [
                'category' => 'technical',
                'title' => [
                    'en' => 'App Freezing, Crashing, or Not Responding',
                    'hi' => 'ऐप रुक रहा है, क्रैश हो रहा है या खुल नहीं रहा',
                    'mr' => 'अ‍ॅप क्रॅश होत आहे किंवा व्यवस्थित चालत नाही'
                ],
                'summary' => [
                    'en' => 'Troubleshooting device performance, memory cache, and Android compatibility.',
                    'hi' => 'डिवाइस प्रदर्शन, कैश मेमोरी और ऐप क्रैश का समाधान।',
                    'mr' => 'कॅश मेमरी साफ करणे आणि अ‍ॅप कार्यक्षमतेच्या समस्या सोडवणे.'
                ],
                'steps' => [
                    'en' => [
                        'Ensure you are running the latest version of Quizora (Version 2.0.0). Check Settings > About Quizora.',
                        'Clear the app cache: Open phone Settings > Apps > Quizora > Storage > Clear Cache.',
                        'Ensure your device has at least 250 MB of free internal storage space.',
                        'Restart your mobile device to clear background system memory.'
                    ],
                    'hi' => [
                        'सुनिश्चित करें कि आप क्विज़ोरा का नवीनतम संस्करण (2.0.0) उपयोग कर रहे हैं।',
                        'फोन की Settings > Apps > Quizora > Storage > Clear Cache पर जाकर कैश साफ करें।',
                        'सुनिश्चित करें कि फोन में कम से कम 250 MB खाली स्टोरेज हो।',
                        'फोन को रीस्टार्ट (पुनः प्रारंभ) करें।'
                    ],
                    'mr' => [
                        'तुम्ही Quizora चे अद्ययावत व्हर्जन (2.0.0) वापरत असल्याची खात्री करा.',
                        'फोनच्या Settings > Apps > Quizora > Storage मध्ये जाऊन Clear Cache करा.',
                        'मोबाईलमध्ये किमान २५० MB मोकळी जागा असल्याचे तपासा.',
                        'तुमचा मोबाईल एकदा रीस्टार्ट करून पुन्हा प्रयत्न करा.'
                    ]
                ],
                'aliases' => [
                    'app crash', 'app not opening', 'loading slow', 'freezing', 'error message', 'app problem',
                    'ऐप क्रैश हो रहा', 'ऐप बंद हो रहा', 'ऐप नहीं खुल रहा', 'एरर आ रहा है',
                    'अ‍ॅप क्रॅश होत आहे', 'अ‍ॅप बंद पडत आहे', 'अ‍ॅप उघडत नाही', 'अडकून पडले',
                    'app crash hot ahe', 'app band padat ahe', 'app chalat nahi', 'hang hot ahe'
                ]
            ]
        ];
    }

    /**
     * Match user query to best problem using deterministic scoring
     */
    public static function matchProblem(string $query, string $lang = self::LANG_EN): array {
        $normalized = mb_strtolower(trim($query), 'UTF-8');
        // Remove excessive punctuation
        $clean = preg_replace('/[?!.,;:_\-\/\\\\]+/u', ' ', $normalized);
        $clean = preg_replace('/\s+/u', ' ', $clean);

        if (empty($clean)) {
            return ['status' => 'EMPTY', 'matches' => []];
        }

        $catalog = self::getProblemCatalog();
        $scores = [];

        foreach ($catalog as $key => $item) {
            $score = 0;
            $aliases = $item['aliases'];

            foreach ($aliases as $alias) {
                $aliasNorm = mb_strtolower(trim($alias), 'UTF-8');
                if ($clean === $aliasNorm) {
                    $score += 100; // Exact match
                    break;
                }
                if (mb_strpos($clean, $aliasNorm) !== false) {
                    $score += 60; // Substring match
                } elseif (mb_strpos($aliasNorm, $clean) !== false) {
                    $score += 40;
                } else {
                    // Token overlap
                    $queryTokens = explode(' ', $clean);
                    $aliasTokens = explode(' ', $aliasNorm);
                    $intersect = array_intersect($queryTokens, $aliasTokens);
                    if (count($intersect) >= 2) {
                        $score += (count($intersect) * 15);
                    }
                }
            }

            if ($score > 0) {
                $scores[$key] = $score;
            }
        }

        if (empty($scores)) {
            return ['status' => 'NO_MATCH', 'matches' => []];
        }

        arsort($scores);
        $topScore = reset($scores);
        $topKey = key($scores);

        // If strong match (score >= 60)
        if ($topScore >= 60) {
            return [
                'status' => 'EXACT',
                'problem_key' => $topKey,
                'problem' => self::formatProblemResponse($topKey, $lang)
            ];
        }

        // Check approved database/static FAQs
        $faqMatches = self::searchFaqs($query, $lang);
        if (!empty($faqMatches) && $faqMatches[0]['score'] >= 50) {
            return [
                'status' => 'FAQ_MATCH',
                'faq' => $faqMatches[0]
            ];
        }

        // Multiple possible ambiguous matches
        $candidateKeys = array_slice(array_keys($scores), 0, 3);
        $candidates = [];
        foreach ($candidateKeys as $k) {
            $candidates[] = [
                'key' => $k,
                'title' => $catalog[$k]['title'][$lang] ?? $catalog[$k]['title']['en']
            ];
        }

        return [
            'status' => 'AMBIGUOUS',
            'candidates' => $candidates
        ];
    }

    /**
     * Search database and static FAQs for matching student queries
     */
    public static function searchFaqs(string $query, string $lang = self::LANG_EN): array {
        $normalized = mb_strtolower(trim($query), 'UTF-8');
        $clean = preg_replace('/[?!.,;:_\-\/\\\\]+/u', ' ', $normalized);
        $clean = preg_replace('/\s+/u', ' ', $clean);
        $tokens = array_filter(explode(' ', $clean), function($t) { return mb_strlen($t) >= 3; });

        if (empty($clean)) {
            return [];
        }

        $results = [];

        // 1. Search database if available
        if (class_exists('Database')) {
            try {
                $pdo = Database::getConnection();
                $stmt = $pdo->query("
                    SELECT f.id, f.category_key, t.language_code, t.question, t.answer
                    FROM help_faqs f
                    JOIN help_faq_translations t ON t.faq_id = f.id
                    WHERE f.is_published = 1
                ");
                $rows = $stmt->fetchAll(PDO::FETCH_ASSOC);

                $byFaq = [];
                foreach ($rows as $r) {
                    $id = (int)$r['id'];
                    if (!isset($byFaq[$id])) {
                        $byFaq[$id] = [
                            'id' => $id,
                            'category' => $r['category_key'],
                            'translations' => []
                        ];
                    }
                    $byFaq[$id]['translations'][$r['language_code']] = [
                        'question' => $r['question'],
                        'answer' => $r['answer']
                    ];
                }

                foreach ($byFaq as $id => $faq) {
                    $score = 0;
                    foreach ($faq['translations'] as $tLang => $tData) {
                        $qNorm = mb_strtolower(trim($tData['question']), 'UTF-8');
                        if ($clean === $qNorm || mb_strpos($clean, $qNorm) !== false || mb_strpos($qNorm, $clean) !== false) {
                            $score = max($score, 80);
                        } else {
                            $qTokens = array_filter(explode(' ', preg_replace('/[?!.,;:_\-\/\\\\]+/u', ' ', $qNorm)));
                            $intersect = array_intersect($tokens, $qTokens);
                            if (!empty($intersect)) {
                                $score = max($score, count($intersect) * 20);
                            }
                        }
                    }
                    if ($score >= 40) {
                        $preferred = $faq['translations'][$lang] ?? ($faq['translations']['en'] ?? reset($faq['translations']));
                        $results[] = [
                            'id' => $id,
                            'score' => $score,
                            'category' => $faq['category'],
                            'question' => $preferred['question'],
                            'answer' => $preferred['answer']
                        ];
                    }
                }
            } catch (Throwable $e) {}
        }

        // 2. Also check static FAQs
        if (empty($results)) {
            foreach (self::getFaqs($lang) as $sf) {
                $score = 0;
                foreach (['en', 'hi', 'mr'] as $l) {
                    if (isset($sf['question'][$l])) {
                        $qNorm = mb_strtolower(trim($sf['question'][$l]), 'UTF-8');
                        if ($clean === $qNorm || mb_strpos($clean, $qNorm) !== false || mb_strpos($qNorm, $clean) !== false) {
                            $score = max($score, 80);
                        } else {
                            $qTokens = array_filter(explode(' ', preg_replace('/[?!.,;:_\-\/\\\\]+/u', ' ', $qNorm)));
                            $intersect = array_intersect($tokens, $qTokens);
                            if (!empty($intersect)) {
                                $score = max($score, count($intersect) * 20);
                            }
                        }
                    }
                }
                if ($score >= 40) {
                    $results[] = [
                        'id' => (int)$sf['id'],
                        'score' => $score,
                        'category' => 'general',
                        'question' => $sf['question'][$lang] ?? $sf['question']['en'],
                        'answer' => $sf['answer'][$lang] ?? $sf['answer']['en']
                    ];
                }
            }
        }

        if (!empty($results)) {
            usort($results, function($a, $b) {
                return $b['score'] <=> $a['score'];
            });
        }

        return $results;
    }

    /**
     * Resolve screenshot relative path to full URL
     */
    public static function getScreenshotUrl(?string $path): ?string {
        if (empty($path)) {
            return null;
        }
        if (str_starts_with($path, 'http://') || str_starts_with($path, 'https://')) {
            return $path;
        }
        $base = getenv('APP_URL') ?: 'https://ais-dev-bqubfucevwrgxfpec6lzql-490664202631.asia-southeast1.run.app';
        return rtrim($base, '/') . '/' . ltrim($path, '/');
    }

    /**
     * Format a complete troubleshooting response for a problem key
     */
    public static function formatProblemResponse(string $problemKey, string $lang = self::LANG_EN): ?array {
        $catalog = self::getProblemCatalog();
        if (!isset($catalog[$problemKey])) {
            return null;
        }

        $item = $catalog[$problemKey];
        $screenshotPath = $item['screenshot_path'] ?? null;

        // Check if database overrides or unpublishes this problem
        if (class_exists('Database')) {
            try {
                $pdo = Database::getConnection();
                $artStmt = $pdo->prepare("SELECT screenshot_path, is_published FROM help_articles WHERE problem_key = :pk LIMIT 1");
                $artStmt->execute([':pk' => $problemKey]);
                $row = $artStmt->fetch(PDO::FETCH_ASSOC);
                if ($row) {
                    if (isset($row['is_published']) && !(bool)$row['is_published']) {
                        return null; // Unpublished article is hidden from students
                    }
                    if (!empty($row['screenshot_path'])) {
                        $screenshotPath = $row['screenshot_path'];
                    }
                }
            } catch (Throwable $e) {
                // Ignore DB error and fallback to static catalog
            }
        }

        $title = $item['title'][$lang] ?? $item['title']['en'];
        $summary = $item['summary'][$lang] ?? $item['summary']['en'];
        $steps = $item['steps'][$lang] ?? $item['steps']['en'];
        $caption = $item['screenshot_caption'][$lang] ?? ($item['screenshot_caption']['en'] ?? null);
        $alt = $item['screenshot_alt'][$lang] ?? ($item['screenshot_alt']['en'] ?? null);

        // Verify if physical file exists or is remote URL
        $screenshotUrl = null;
        if (!empty($screenshotPath)) {
            $realPath = __DIR__ . '/../../' . ltrim($screenshotPath, '/');
            if (str_starts_with($screenshotPath, 'http://') || str_starts_with($screenshotPath, 'https://') || is_file($realPath)) {
                $screenshotUrl = self::getScreenshotUrl($screenshotPath);
            }
        }

        return [
            'problem_key' => $problemKey,
            'category_key' => $item['category'],
            'title' => $title,
            'summary' => $summary,
            'steps' => $steps,
            'screenshot_path' => $screenshotPath,
            'screenshot_url' => $screenshotUrl,
            'screenshot_caption' => $caption,
            'screenshot_alt' => $alt,
            'solve_prompt' => self::getSolvePrompt($lang),
            'options' => [
                ['action' => 'SOLVED', 'label' => self::getLabel('btn_solved', $lang)],
                ['action' => 'UNSOLVED', 'label' => self::getLabel('btn_unsolved', $lang)],
                ['action' => 'RAISE_COMPLAINT', 'label' => self::getLabel('btn_complaint', $lang)]
            ]
        ];
    }

    /**
     * Localized prompts and strings
     */
    public static function getWelcomeText(string $lang = self::LANG_EN): string {
        switch ($lang) {
            case self::LANG_HI:
                return "क्विज़ोरा हेल्प में आपका स्वागत है!\nआज आप किस समस्या का सामना कर रहे हैं? नीचे एक श्रेणी चुनें या अपनी समस्या लिखें।";
            case self::LANG_MR:
                return "Quizora Help मध्ये तुमचे स्वागत आहे!\nतुम्हाला कोणती समस्या येत आहे? खालील पर्याय निवडा किंवा तुमची समस्या टाईप करा.";
            case self::LANG_EN:
            default:
                return "Welcome to Quizora Help!\nWhat problem are you facing today? Choose a category below or type your issue.";
        }
    }

    public static function getSolvePrompt(string $lang = self::LANG_EN): string {
        switch ($lang) {
            case self::LANG_HI:
                return "क्या इससे आपकी समस्या का समाधान हुआ?";
            case self::LANG_MR:
                return "या उपायामुळे तुमची समस्या सुटली का?";
            case self::LANG_EN:
            default:
                return "Did this solve your problem?";
        }
    }

    public static function getLabel(string $key, string $lang = self::LANG_EN): string {
        $labels = [
            'btn_solved' => [
                'en' => 'Yes, Problem Solved',
                'hi' => 'हाँ, समस्या हल हो गई',
                'mr' => 'होय, समस्या सुटली'
            ],
            'btn_unsolved' => [
                'en' => 'No, Still Facing Problem',
                'hi' => 'नहीं, अभी भी समस्या है',
                'mr' => 'नाही, अजूनही अडचण आहे'
            ],
            'btn_complaint' => [
                'en' => 'Raise a Complaint',
                'hi' => 'शिकायत दर्ज करें',
                'mr' => 'तक्रार दाखल करा'
            ],
            'msg_solved' => [
                'en' => 'Great! Glad we could help you solve this issue. Tap below anytime if you need further assistance.',
                'hi' => 'बहुत बढ़िया! हमें खुशी है कि आपकी समस्या हल हो गई। किसी अन्य सहायता के लिए नीचे टैप करें।',
                'mr' => 'छान! तुमची अडचण सोडवण्यात आम्हाला आनंद झाला. अधिक मदतीसाठी कधीही संपर्क करा.'
            ],
            'msg_escalate' => [
                'en' => 'We are sorry that the troubleshooting steps did not resolve your issue. You can raise a formal complaint directly to the administrator.',
                'hi' => 'हमें खेद है कि इन चरणों से आपकी समस्या हल नहीं हुई। आप सीधे प्रशासक को औपचारिक शिकायत दर्ज कर सकते हैं।',
                'mr' => 'क्षमस्व, या उपायांनी तुमची समस्या सुटली नाही. तुम्ही थेट प्रशासनाकडे तक्रार नोंदवू शकता.'
            ]
        ];

        return $labels[$key][$lang] ?? $labels[$key]['en'] ?? $key;
    }

    /**
     * Localized FAQs list for Help & Support home screen
     */
    public static function getFaqs(string $lang = self::LANG_EN): array {
        return [
            [
                'id' => 1,
                'question' => [
                    'en' => 'How do I take a scheduled assessment?',
                    'hi' => 'निर्धारित परीक्षा कैसे दें?',
                    'mr' => 'नियोजित परीक्षा कशी द्यावी?'
                ],
                'answer' => [
                    'en' => 'Tap the Assessments tab on the bottom navigation bar. Tests assigned to your class or group will be listed under \'Available Tests\'. When the scheduled start time arrives, tap \'Start Assessment\' to begin.',
                    'hi' => 'नीचे दिए गए नेविगेशन बार में Assessments टैब पर जाएं। आपकी क्लास या ग्रुप को दिए गए टेस्ट \'Available Tests\' में दिखेंगे। समय होने पर \'Start Assessment\' दबाएं।',
                    'mr' => 'खालील नेव्हिगेशन बारमधील Assessments टॅबवर टॅप करा. तुमच्या वर्गासाठी नियुक्त केलेल्या चाचण्या \'Available Tests\' मध्ये दिसतील. वेळ झाल्यावर \'Start Assessment\' दाबा.'
                ]
            ],
            [
                'id' => 2,
                'question' => [
                    'en' => 'What happens if my network disconnects during an exam?',
                    'hi' => 'यदि परीक्षा के दौरान इंटरनेट बंद हो जाए तो क्या होगा?',
                    'mr' => 'परीक्षेदरम्यान इंटरनेट बंद पडल्यास काय होते?'
                ],
                'answer' => [
                    'en' => 'Your answers are automatically saved to the server as you select them. If your connection drops, reconnect and reopen the test from \'Available Tests\' to resume before the server deadline expires.',
                    'hi' => 'आपके उत्तर चुनते ही अपने आप सर्वर पर सुरक्षित हो जाते हैं। यदि नेट कट जाए, तो तुरंत कनेक्ट करके समय सीमा समाप्त होने से पहले टेस्ट को फिर से खोलें।',
                    'mr' => 'तुम्ही पर्याय निवडताच तुमची उत्तरे सर्व्हरवर आपोआप सेव्ह होतात. कनेक्शन तुटल्यास, त्वरित इंटरनेट सुरू करून अंतिम मुदतीपूर्वी पुन्हा टेस्ट उघडा.'
                ]
            ],
            [
                'id' => 3,
                'question' => [
                    'en' => 'When are test results and ranks published?',
                    'hi' => 'परीक्षा परिणाम और रैंक कब प्रकाशित किए जाते हैं?',
                    'mr' => 'परीक्षेचा निकाल आणि रँक कधी जाहीर केली जाते?'
                ],
                'answer' => [
                    'en' => 'Assessment results and performance rankings are published after the evaluation window closes and your administrator officially publishes them. You will receive an in-app notification.',
                    'hi' => 'परीक्षा परिणाम और रैंकिंग मूल्यांकन विंडो बंद होने और प्रशासक द्वारा आधिकारिक रूप से प्रकाशित करने के बाद जारी किए जाते हैं। आपको इन-ऐप नोटिफिकेशन मिलेगा।',
                    'mr' => 'प्रशासकांनी निकाल प्रसिद्ध केल्यानंतर निकाल आणि रँक जाहीर होतात. निकाल जाहीर झाल्यावर तुम्हाला नोटिफिकेशन मिळेल.'
                ]
            ],
            [
                'id' => 4,
                'question' => [
                    'en' => 'How do I change my personal details or class?',
                    'hi' => 'मैं अपनी व्यक्तिगत जानकारी या क्लास कैसे बदल सकता हूँ?',
                    'mr' => 'मी माझी वैयक्तिक माहिती किंवा वर्ग कसा बदलू शकतो?'
                ],
                'answer' => [
                    'en' => 'Navigate to Profile > Edit Profile. You can update your primary email with OTP verification, or submit name, class, and location change requests for administrator approval.',
                    'hi' => 'Profile > Edit Profile पर जाएं। आप ओटीपी सत्यापन के साथ अपना प्राथमिक ईमेल अपडेट कर सकते हैं, या नाम और क्लास में बदलाव के लिए अनुरोध भेज सकते हैं।',
                    'mr' => 'Profile > Edit Profile वर जा. तुम्ही ओटीपी पडताळणीसह तुमचा ईमेल अपडेट करू शकता किंवा नाव आणि वर्गात बदलासाठी विनंती पाठवू शकता.'
                ]
            ]
        ];
    }
}
