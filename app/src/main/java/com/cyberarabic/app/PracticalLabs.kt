package com.cyberarabic.app

import android.content.Context
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

internal data class PracticalLabStep(
    val id: String,
    val title: String,
    val situation: String,
    val evidence: String,
    val question: String,
    val choices: List<String>,
    val correctIndex: Int,
    val hints: List<String>,
    val explanation: String,
    val task: String
)

internal data class PracticalLab(
    val id: String,
    val domain: String,
    val level: String,
    val title: String,
    val objective: String,
    val steps: List<PracticalLabStep>
)

internal object PracticalLabsCatalog {
    val labs = listOf(
        PracticalLab("lab-wifi-baseline", "الشبكات وWi-Fi", "مبتدئ", "تشخيص اتصال Wi-Fi",
            "تمييز مشكلة الإشارة عن البوابة وDNS والاتصال الخارجي باستخدام بيانات محاكاة.",
            listOf(
                PracticalLabStep("wifi-1", "ابدأ بتحديد النطاق", "جهازك متصل بشبكة منزلية تملكها، لكن فتح المواقع بطيء.",
                    "محاكاة: حالة Wi-Fi = متصل؛ عنوان IP = 192.168.1.24؛ قوة الإشارة = -78 dBm.",
                    "ما أول استنتاج يمكن دعمه من هذه البيانات؟",
                    listOf("الإشارة ضعيفة نسبياً وقد تؤثر في الأداء", "خادم DNS متوقف بالتأكيد", "الراوتر مخترق", "مزود الإنترنت مفصول حتماً"), 0,
                    listOf("قيمة RSSI السالبة الأقرب إلى الصفر تعني إشارة أقوى عادة.", "قارن -78 dBm بقيمة أقوى مثل -50 dBm.", "البيانات تشير إلى ضعف الإشارة، لكنها لا تثبت سبباً وحيداً."),
                    "قيمة -78 dBm تعني إشارة أضعف من -50 dBm. هذه قرينة على جودة الوصلة اللاسلكية، وليست دليلاً كافياً على عطل DNS أو اختراق.",
                    "قِس الإشارة في موضعين مختلفين من منزلك، وسجّل الفرق دون تغيير إعدادات الراوتر."),
                PracticalLabStep("wifi-2", "تحقق من البوابة", "تريد معرفة هل جهازك يستطيع الوصول إلى الراوتر المحلي.",
                    "محاكاة: عنوان البوابة = 192.168.1.1؛ اختبار الوصول إلى البوابة = فشل متكرر.",
                    "أي فرضية تختبرها أولاً؟",
                    listOf("مشكلة في الوصلة المحلية أو إعدادات الشبكة قبل الإنترنت", "مشكلة في شهادة TLS لموقع بعيد", "كلمة مرور حساب موقع", "انتهاء صلاحية نطاق DNS العام"), 0,
                    listOf("البوابة هي نقطة الخروج من الشبكة المحلية.", "فشل الوصول إليها يسبق منطقياً اختبار خدمة بعيدة.", "ابدأ بفحص الاتصال المحلي والعنوان والقناع والبوابة."),
                    "إذا تعذر الوصول إلى البوابة، فابدأ بطبقة الاتصال المحلية: الإشارة، الارتباط بنقطة الوصول، عنوان IP، والقناع. لا تقفز إلى تشخيص الإنترنت الخارجي.",
                    "في جهازك، افتح تفاصيل شبكة تملكها وسجّل عنوان البوابة وحالة الاتصال المحلي."),
                PracticalLabStep("wifi-3", "افصل DNS عن الاتصال", "أصبحت البوابة تستجيب، لكن أسماء النطاقات لا تُحل.",
                    "محاكاة: الوصول إلى البوابة = ناجح؛ استعلام DNS تجريبي = مهلة؛ عنوان IP اختباري موثق = قابل للوصول.",
                    "ما المجال الأكثر احتمالاً للفحص الآن؟",
                    listOf("إعداد DNS أو مسار الوصول إلى محلل الأسماء", "قوة إشارة Bluetooth", "تحديث شاشة الهاتف", "تغيير عنوان MAC عشوائياً"), 0,
                    listOf("الطبقة المحلية تعمل حسب الدليل.", "الفشل مرتبط بترجمة الاسم إلى عنوان.", "افحص محلل DNS والإعدادات دون تغيير عشوائي."),
                    "نجاح الوصول إلى البوابة مع فشل استعلام DNS يوجه التحقيق إلى محلل الأسماء أو مساره. يجب تكرار الاختبار بمحلل موثوق ضمن شبكة تملكها.",
                    "دوّن خادم DNS الذي يعرضه جهازك وقارن النتيجة مع اختبار موثق وآمن."),
                PracticalLabStep("wifi-4", "اكتب تقريراً منضبطاً", "انتهت المحاكاة، ويجب أن ترفع تقريراً لا يتجاوز ما تثبته الأدلة.",
                    "محاكاة: إشارة ضعيفة في موضع واحد؛ البوابة نجحت بعد إعادة الاتصال؛ استعلام DNS الأول انتهت مهلته ثم نجح.",
                    "أي خلاصة مهنية أدق؟",
                    listOf("ظهرت مؤشرات متقطعة على جودة الإشارة وDNS؛ يلزم تكرار القياس قبل الجزم بالسبب", "تم اختراق الراوتر", "مزود الخدمة مسؤول قطعاً", "لا توجد أي مشكلة لأن الاختبار الأخير نجح"), 0,
                    listOf("التقرير الجيد يفرق بين الملاحظة والاستنتاج.", "النجاح اللاحق لا يمحو الفشل السابق ولا يثبت سببه.", "استخدم لغة احتمالية وحدد ما يحتاج إلى إعادة قياس."),
                    "التقرير المهني يذكر النتائج كما ظهرت، ويحدد حدودها، ويقترح إعادة القياس. لا يعلن اختراقاً أو مسؤولية جهة دون دليل.",
                    "اكتب ثلاث نقاط: الملاحظة، الفرضية، والاختبار التالي.")
            )),
        PracticalLab("lab-web-auth", "أمن الويب", "متوسط", "مراجعة جلسة تسجيل الدخول",
            "فهم دورة الجلسة وخصائص Cookie ومخاطر إعداداتها في تطبيق تدريبي.",
            listOf(
                PracticalLabStep("web-1", "افهم رمز الجلسة", "تراجع تطبيقاً تجريبياً بعد تسجيل الدخول.",
                    "محاكاة HTTP: Set-Cookie: session=DEMO; Path=/; HttpOnly; Secure; SameSite=Lax",
                    "ما وظيفة HttpOnly هنا؟",
                    listOf("منع JavaScript في الصفحة من قراءة Cookie عبر document.cookie", "تشفير قيمة Cookie وحدها", "منع إرسال Cookie في HTTPS", "إنهاء الجلسة بعد دقيقة"), 0,
                    listOf("هذه خاصية وصول من جهة المتصفح.", "ليست بديلاً عن Secure أو التشفير أثناء النقل.", "HttpOnly يحد من قراءة JavaScript للـCookie."),
                    "HttpOnly يقلل إمكانية سرقة Cookie عبر JavaScript في بعض سيناريوهات XSS، لكنه لا يمنع كل أنواع إساءة استخدام الجلسة.",
                    "راجع خصائص Cookies في تطبيق محلي تملكه ولا تنسخ رموز جلسات حقيقية."),
                PracticalLabStep("web-2", "راجع Secure", "لاحظت أن Cookie جلسة لا تحتوي على الخاصية Secure.",
                    "محاكاة: Set-Cookie: session=DEMO; HttpOnly; SameSite=Lax",
                    "ما الخطر الذي تعالجه Secure؟",
                    listOf("تقييد إرسال Cookie إلى اتصالات HTTPS", "منع كل هجمات CSRF", "تشفير قاعدة البيانات", "إخفاء عنوان IP للخادم"), 0,
                    listOf("فكر في حماية Cookie أثناء النقل.", "Secure مرتبطة ببروتوكول HTTPS.", "لا تخلط بينها وبين HttpOnly."),
                    "Secure تجعل المتصفح يرسل Cookie عبر HTTPS فقط. يجب أيضاً فرض HTTPS على الموقع وتفعيل HSTS حيث يلائم.",
                    "تحقق في بيئة محلية من خصائص Cookie قبل وبعد إضافة Secure."),
                PracticalLabStep("web-3", "قيّم SameSite", "تحتاج إلى تقليل إرسال الجلسة في طلبات المواقع الأخرى.",
                    "محاكاة: SameSite غير محددة؛ التطبيق يستخدم نماذج حساسة.",
                    "ما الإجراء الدفاعي الأنسب؟",
                    listOf("اختيار SameSite مناسب للتدفق واختبار التوافق، مع حماية CSRF مستقلة عند الحاجة", "اعتبار SameSite بديلاً مطلقاً عن كل حماية CSRF", "حذف المصادقة", "جعل الجلسة دائمة"), 0,
                    listOf("SameSite يؤثر في إرسال Cookie عبر سياقات المواقع.", "هناك قيم Strict وLax وNone ولكل منها أثر.", "اختر السياسة بعد فهم تدفق التطبيق، ولا تعتمد عليها وحدها."),
                    "SameSite يحد من بعض الطلبات العابرة للمواقع، لكن تصميم حماية CSRF يعتمد على السياق ونوع الطلبات والتوافق. لا توجد قيمة واحدة مناسبة لكل التطبيقات.",
                    "ارسم تدفق تسجيل الدخول والطلبات الحساسة في تطبيق تدريبي وحدد أين تحتاج حماية CSRF."),
                PracticalLabStep("web-4", "اختبر انتهاء الجلسة", "المستخدم يضغط تسجيل الخروج لكن Cookie القديمة ما زالت تُقبل.",
                    "محاكاة: logout يعيد 200؛ طلب لاحق باستخدام الجلسة القديمة يعيد 200 أيضاً.",
                    "ما الإصلاح الجوهري؟",
                    listOf("إبطال الجلسة من جهة الخادم عند تسجيل الخروج", "إخفاء زر تسجيل الخروج", "تغيير لون الصفحة", "حذف سجل المتصفح فقط"), 0,
                    listOf("حذف Cookie من المتصفح لا يكفي إذا بقيت الجلسة صالحة.", "اسأل: هل الخادم ما زال يقبل الرمز القديم؟", "الإبطال يجب أن يحدث في جهة الخادم."),
                    "يجب إبطال معرف الجلسة أو تدويره وفق التصميم في جهة الخادم. حذف Cookie محلياً وحده لا يضمن إلغاء صلاحية الرمز المسروق أو المنسوخ.",
                    "اكتب حالة اختبار: تسجيل دخول، تسجيل خروج، ثم محاولة استخدام جلسة اختبار قديمة والتأكد من رفضها.")
            )),
        PracticalLab("lab-linux-logs", "Linux والأنظمة", "مبتدئ", "قراءة سجلات Linux",
            "استخراج مؤشرات أولية من سجل تجريبي دون تنفيذ أوامر على جهاز حقيقي.",
            listOf(
                PracticalLabStep("linux-1", "حدد وقت الحدث", "تراجع سجلاً بعد تنبيه عن محاولات دخول غير معتادة.",
                    "محاكاة سجل: 2026-12-03T10:01:00Z sshd: Failed password for test from 192.0.2.44",
                    "ما أول معلومة تربط بها الأحداث؟",
                    listOf("الطابع الزمني مع مصدر السجل", "لون الطرفية", "اسم مجلد سطح المكتب", "إصدار مشغل الصوت"), 0,
                    listOf("السجل يحتوي على وقت ومكوّن ومتن الحدث.", "الوقت يساعد في ربط الأحداث عبر مصادر مختلفة.", "ابدأ بتوحيد المنطقة الزمنية."),
                    "الطابع الزمني والمصدر أساسيان لبناء خط زمني. يجب مراعاة المنطقة الزمنية وانحراف الساعة قبل ربط السجلات.",
                    "استخرج أوقات ثلاثة أسطر تجريبية ورتبها زمنياً."),
                PracticalLabStep("linux-2", "ميّز الفشل عن النجاح", "تظهر محاولات دخول متعددة لحساب تدريبي.",
                    "محاكاة: Failed password for test؛ Accepted publickey for admin؛ session opened for admin.",
                    "أي حدث يمثل مصادقة ناجحة؟",
                    listOf("Accepted publickey", "Failed password", "Connection closed before auth", "Invalid user"), 0,
                    listOf("ابحث عن كلمة Accepted في سجل sshd.", "لا تخلط بين فتح اتصال TCP ونجاح المصادقة.", "Accepted publickey يدل على نجاح المصادقة بالمفتاح."),
                    "رسالة Accepted publickey تشير إلى نجاح مصادقة SSH باستخدام مفتاح. يلزم ربطها بالحساب والوقت والمصدر لتحديد ما إذا كانت متوقعة.",
                    "صنّف أسطر سجل تدريبية إلى فشل مصادقة ونجاح مصادقة واتصال غير مكتمل."),
                PracticalLabStep("linux-3", "تحقق من هوية العملية", "وجدت عملية غير مألوفة وتريد فهم مالكها ومصدرها.",
                    "محاكاة: PID=2480؛ USER=service-demo؛ COMMAND=/opt/demo/worker؛ START=10:03Z",
                    "ما البيانات الإضافية الأهم قبل الحكم؟",
                    listOf("مسار الملف ومالك الخدمة وسجل التشغيل والتوقيع/مصدر الحزمة", "اسم خلفية الشاشة", "عدد أيقونات سطح المكتب", "تغيير كلمة مرور كل المستخدمين فوراً دون تحقق"), 0,
                    listOf("اسم العملية وحده لا يكفي.", "تحقق من المصدر والمالك والمسار وسياق التشغيل.", "اجمع أدلة قابلة للتحقق قبل اتخاذ إجراء."),
                    "لا تحكم على عملية من اسمها فقط. اربط المسار والمالك والحزمة ومصدر التثبيت والاتصالات والسجلات، مع حفظ الأدلة.",
                    "أنشئ بطاقة أدلة للعملية التجريبية: PID والمالك والمسار والوقت ومصدر الحزمة."),
                PracticalLabStep("linux-4", "احفظ الدليل", "تحتاج إلى مشاركة نتائج التحقيق مع الفريق.",
                    "محاكاة: السجلات قد تُدوّر؛ لا يوجد توثيق لقيمة hash للنسخة المحفوظة.",
                    "ما الإجراء الأفضل لحفظ سلامة الدليل؟",
                    listOf("نسخة للقراءة فقط مع وقت الجمع وبيانات المصدر وقيمة hash وسلسلة حيازة", "تعديل السجل لإزالة الأسطر المزعجة", "إعادة تشغيل الجهاز دون توثيق", "إرسال كلمة مرور المسؤول بالبريد"), 0,
                    listOf("فكر في قابلية التحقق لاحقاً.", "سجل من جمع الدليل ومتى وكيف.", "وثّق المصدر والهاش وسلسلة الحيازة."),
                    "التوثيق يشمل وقت الجمع ومصدره وطريقة الحصول عليه وقيمة hash وصلاحيات الوصول وسلسلة الحيازة. لا تعدل الأصل.",
                    "اكتب نموذج سلسلة حيازة مختصر لعينة سجل افتراضية.")
            )),
        PracticalLab("lab-android-permissions", "أمن Android", "متقدم", "مراجعة أذونات تطبيق",
            "تقييم مبدأ أقل صلاحية وربط الإذن بوظيفة التطبيق.",
            listOf(
                PracticalLabStep("android-1", "اربط الإذن بالوظيفة", "تطبيق مصباح بسيط يطلب الموقع وجهات الاتصال والميكروفون.",
                    "محاكاة manifest: CAMERA=false؛ RECORD_AUDIO=true؛ ACCESS_FINE_LOCATION=true؛ READ_CONTACTS=true",
                    "ما التقييم الأولي الأدق؟",
                    listOf("هناك أذونات تبدو غير متناسبة مع وظيفة المصباح وتحتاج تبريراً", "كل الأذونات طبيعية لكل التطبيقات", "وجود الإذن يثبت سرقة البيانات", "يجب منح جميع الأذونات دائماً"), 0,
                    listOf("قارن كل إذن بالوظيفة الأساسية.", "اطلب مبرراً واضحاً لكل صلاحية حساسة.", "عدم التناسب مؤشر للمراجعة وليس إثبات إساءة."),
                    "الإذن الزائد يوسع سطح المخاطر، لكنه لا يثبت وحده إساءة الاستخدام. افحص الحاجة الفعلية ومسارات الكود وسياسة الخصوصية.",
                    "صنف أذونات تطبيق تدريبي إلى ضروري ومشروط وغير مبرر."),
                PracticalLabStep("android-2", "افهم وقت الطلب", "يحتاج تطبيق خرائط إلى الموقع أثناء استخدام ميزة الملاحة.",
                    "محاكاة: التطبيق يطلب صلاحية الموقع الدقيق دائماً حتى عند عدم تشغيل الملاحة.",
                    "ما مبدأ التصميم الأفضل؟",
                    listOf("طلب أقل نطاق ومدة لازمين وقت استخدام الميزة مع بديل تقريبي إن أمكن", "طلب كل الأذونات عند أول تشغيل", "إخفاء سبب الطلب", "إعادة الطلب بعد كل نقرة"), 0,
                    listOf("فكر في تقليل النطاق والمدة.", "السياق يحدد متى يحتاج التطبيق الصلاحية.", "اطلبها عند الحاجة واشرح السبب."),
                    "اطلب الصلاحية في سياق الميزة وبأقل نطاق ممكن. وفر مساراً بديلاً عندما لا يحتاج المستخدم إلى دقة عالية.",
                    "ارسم رحلة المستخدم التي تبرر طلب الموقع وحدد متى يمكن الاستغناء عنه."),
                PracticalLabStep("android-3", "راجع التخزين", "يخزن التطبيق رمز وصول داخل ملف إعدادات نصي مشترك.",
                    "محاكاة: access_token محفوظ في ملف قابل للنسخ الاحتياطي ضمن مساحة التطبيق.",
                    "ما الخطر الأساسي؟",
                    listOf("احتمال كشف الرمز عبر نسخ احتياطي أو تسرب تخزين أو وصول غير مناسب", "تلف الشاشة", "انخفاض دقة GPS", "تغيير لغة النظام"), 0,
                    listOf("الرمز سرّ مصادقة.", "اسأل من يستطيع الوصول إلى النسخة أو الملف.", "قلل التخزين، واستخدم تخزيناً آمناً وسياسات نسخ احتياطي مناسبة."),
                    "رموز الوصول أسرار. يجب تقليل عمرها ونطاقها، وتخزينها باستخدام آليات مناسبة، ومنع إدراجها في النسخ الاحتياطي والسجلات وفق نموذج التهديد.",
                    "راجع عينة إعدادات وهمية وحدد الأسرار التي يجب ألا تُحفظ كنص واضح."),
                PracticalLabStep("android-4", "تحقق من الإصلاح", "أزلت إذناً غير ضروري ونقلت الرمز إلى تخزين محمي.",
                    "محاكاة: مراجعة manifest لا تظهر الإذن الزائد؛ فحص النسخ الاحتياطي لا يعثر على الرمز؛ اختبارات الوظائف ناجحة.",
                    "ما الدليل الأقوى على اكتمال الإصلاح؟",
                    listOf("إعادة فحص الأذونات والتخزين والنسخ الاحتياطي مع اختبارات انحدار", "الاعتماد على أن التطبيق يفتح مرة واحدة", "حذف سجل الاختبار", "تغيير اسم التطبيق"), 0,
                    listOf("الإصلاح يحتاج تحققاً مستقلاً.", "تحقق من كل موضع كان معرضاً للمشكلة.", "اجمع نتائج فحص واختبارات انحدار."),
                    "يجب إعادة فحص السطح الذي عولج، واختبار الوظائف المتأثرة، والتأكد من عدم تسرب السر في النسخ الاحتياطي أو السجلات.",
                    "أنشئ قائمة تحقق قبل الإغلاق: manifest، التخزين، النسخ الاحتياطي، السجلات، واختبارات الوظائف.")
            )),
        PracticalLab("lab-api-cloud", "واجهات API والسحابة", "احترافي", "مراجعة صلاحيات API",
            "تحليل سجلات API تجريبية وربط الهوية بالتفويض ومبدأ أقل صلاحية.",
            listOf(
                PracticalLabStep("api-1", "حدد هوية الطلب", "تراجع طلباً إلى خدمة سحابية داخل نطاق تدريبي.",
                    "محاكاة: GET /v1/invoices/INV-204؛ principal=user-A؛ token_scope=invoices:read",
                    "ما الذي لا تثبته هذه البيانات وحدها؟",
                    listOf("أن user-A يملك الفاتورة INV-204", "أن الطلب استخدم نطاق قراءة", "أن المسار يشير إلى مورد فاتورة", "أن الطريقة HTTP هي GET"), 0,
                    listOf("النطاق العام لا يثبت ملكية كل كائن.", "الهوية والمورد شيئان منفصلان.", "يجب فحص التفويض على المورد نفسه."),
                    "وجود هوية صالحة ونطاق invoices:read لا يثبت أن المستخدم يملك الفاتورة المحددة. يجب تطبيق تفويض على مستوى الكائن.",
                    "اكتب جدولاً يربط المستخدمين التجريبيين بالفواتير التي يحق لهم قراءتها."),
                PracticalLabStep("api-2", "اختبر التفويض", "تُظهر بيانات المحاكاة أن user-A قرأ فاتورة مملوكة لـuser-B.",
                    "محاكاة: user-A + INV-204(owner=user-B) -> HTTP 200؛ user-A + INV-103(owner=user-A) -> HTTP 200.",
                    "ما الخلل الأقرب؟",
                    listOf("غياب تحقق ملكية الكائن في الخادم (BOLA)", "ضعف CSS", "خطأ في عرض التاريخ", "انتهاء شهادة TLS بالضرورة"), 0,
                    listOf("قارن السجلين مع اختلاف المالك.", "الطلب الأول يجب ألا ينجح لمجرد معرفة المعرّف.", "هذا نمط تفويض على مستوى الكائن."),
                    "السجل الأول يكشف BOLA/IDOR: الخادم قبل الوصول إلى كائن لا يملكه المستخدم. يجب التحقق من الملكية أو السياسة لكل عملية.",
                    "صمم حالات اختبار لحسابين وسجلين مع عمليات قراءة وتعديل وحذف افتراضية."),
                PracticalLabStep("api-3", "راجع صلاحيات الخدمة", "تستخدم خدمة تقارير دوراً سحابياً واسعاً لإدارة كل موارد الحساب.",
                    "محاكاة: role=ReportWorker؛ permissions=storage:*; database:*; iam:*",
                    "ما التحسين الأفضل؟",
                    listOf("تقليص الدور إلى أقل عمليات وموارد لازمة مع فصل البيئات", "إضافة صلاحيات إدارية أخرى", "مشاركة مفتاح الدور مع المطورين", "تعطيل التسجيل"), 0,
                    listOf("الخدمة تحتاج قراءة تقارير لا إدارة كل الحساب.", "حدد الموارد والأفعال الضرورية فقط.", "طبّق أقل صلاحية وراجعها دورياً."),
                    "الدور واسع أكثر من اللازم. حدد عمليات القراءة المطلوبة ومخازن التقارير فقط، واستخدم هويات خدمة قصيرة العمر ومراجعة دورية.",
                    "اكتب سياسة صلاحيات دنيا افتراضية لخدمة قراءة التقارير دون صلاحيات IAM."),
                PracticalLabStep("api-4", "أغلق المراجعة", "أصلحت التفويض وقلصت دور الخدمة، وتحتاج إلى قرار إغلاق.",
                    "محاكاة: اختبارات user-A على مورد user-B = 403؛ مالك المورد = 200؛ دور التقارير لا يملك IAM؛ السجلات تسجل principal وresource وdecision.",
                    "ما شرط الإغلاق الأفضل؟",
                    listOf("اجتياز اختبارات السماح والمنع ومراجعة الصلاحيات والسجلات دون كشف أسرار", "اختبار حالة النجاح فقط", "حذف سجل التدقيق", "إيقاف كل التنبيهات"), 0,
                    listOf("اختبر الحالات المسموحة والمرفوضة معاً.", "تأكد من تسجيل القرار دون تسجيل الرموز السرية.", "أغلق بعد التحقق من السلوك والتوثيق."),
                    "الإغلاق يتطلب اختبارات إيجابية وسلبية، مراجعة نطاق الصلاحيات، سجلات تدقيق مفيدة لا تحتوي أسراراً، وتوثيق التغيير.",
                    "اكتب معيار قبول يتضمن 403 لغير المالك و200 للمالك وسجل تدقيق خالياً من الرموز.")
            ))
    )
}

@Composable
fun PracticalLabsScreen(context: Context, modifier: Modifier = Modifier) {
    val prefs = remember { context.getSharedPreferences("cyber_arabic_practical_labs", Context.MODE_PRIVATE) }
    var completed by remember {
        mutableStateOf(prefs.getStringSet("completed_steps", emptySet())?.toSet() ?: emptySet())
    }
    var selectedLabId by remember { mutableStateOf(PracticalLabsCatalog.labs.first().id) }
    var stepIndex by remember { mutableIntStateOf(0) }
    var selectedAnswer by remember { mutableIntStateOf(-1) }
    var hintLevel by remember { mutableIntStateOf(0) }
    var checked by remember { mutableStateOf(false) }
    val lab = PracticalLabsCatalog.labs.first { it.id == selectedLabId }
    val step = lab.steps[stepIndex]
    val labDone = lab.steps.count { it.id in completed }
    val totalDone = completed.size
    val isCorrect = selectedAnswer == step.correctIndex

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp)) {
        Card {
            Column(Modifier.padding(14.dp)) {
                Text("المختبرات العملية المتدرجة", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text("خمسة مختبرات، من تشخيص الشبكة إلى مراجعة صلاحيات API. كل الأدلة والنتائج هنا محاكاة ثابتة؛ لا يتم فحص جهازك أو شبكتك أو أي موقع.")
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(progress = { totalDone.toFloat() / PracticalLabsCatalog.labs.sumOf { it.steps.size } }, modifier = Modifier.fillMaxWidth())
                Text("إنجازك: $totalDone / ${PracticalLabsCatalog.labs.sumOf { it.steps.size }} خطوة", style = MaterialTheme.typography.labelMedium)
            }
        }
        Spacer(Modifier.height(10.dp))
        Text("اختر المختبر", fontWeight = FontWeight.Bold)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PracticalLabsCatalog.labs.forEach { item ->
                FilterChip(
                    selected = item.id == selectedLabId,
                    onClick = {
                        selectedLabId = item.id
                        stepIndex = 0
                        selectedAnswer = -1
                        hintLevel = 0
                        checked = false
                    },
                    label = { Text(item.domain) }
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Card {
            Column(Modifier.padding(14.dp)) {
                Text(lab.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("${lab.level} • ${labDone}/${lab.steps.size} خطوات مكتملة", color = MaterialTheme.colorScheme.secondary)
                Spacer(Modifier.height(4.dp))
                Text(lab.objective)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    lab.steps.forEachIndexed { index, item ->
                        AssistChip(
                            onClick = {
                                stepIndex = index
                                selectedAnswer = -1
                                hintLevel = 0
                                checked = false
                            },
                            label = { Text("${index + 1}${if (item.id in completed) " ✓" else ""}") }
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Card {
            Column(Modifier.padding(14.dp)) {
                Text("الخطوة ${stepIndex + 1}: ${step.title}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text("الموقف", fontWeight = FontWeight.SemiBold)
                Text(step.situation)
                Spacer(Modifier.height(8.dp))
                Text("الدليل — بيانات محاكاة", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.tertiary)
                Text(step.evidence)
                Spacer(Modifier.height(8.dp))
                Text(step.question, fontWeight = FontWeight.SemiBold)
                step.choices.forEachIndexed { index, choice ->
                    val color = when {
                        checked && index == step.correctIndex -> MaterialTheme.colorScheme.primaryContainer
                        checked && index == selectedAnswer && !isCorrect -> MaterialTheme.colorScheme.errorContainer
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    }
                    Surface(
                        color = color,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                        onClick = { if (!checked) selectedAnswer = index }
                    ) {
                        Text(choice, Modifier.padding(12.dp))
                    }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { if (hintLevel < step.hints.size) hintLevel++ }) {
                        Text("تلميح ${hintLevel}/${step.hints.size}")
                    }
                    Button(onClick = {
                        checked = true
                        if (selectedAnswer == step.correctIndex && step.id !in completed) {
                            val updated = completed + step.id
                            completed = updated
                            prefs.edit().putStringSet("completed_steps", updated.toMutableSet()).apply()
                        }
                    }, enabled = selectedAnswer >= 0 && !checked) {
                        Text("تحقق من إجابتي")
                    }
                }
                if (hintLevel > 0) {
                    Spacer(Modifier.height(6.dp))
                    Text(step.hints[hintLevel - 1], color = MaterialTheme.colorScheme.tertiary)
                }
                if (checked) {
                    Spacer(Modifier.height(10.dp))
                    Text(if (isCorrect) "إجابة صحيحة" else "ليست الإجابة الصحيحة", fontWeight = FontWeight.Bold,
                        color = if (isCorrect) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                    Text(step.explanation)
                    Spacer(Modifier.height(6.dp))
                    Text("مهمتك التطبيقية", fontWeight = FontWeight.SemiBold)
                    Text(step.task)
                    LinkedLearningSources(context, "labstep:${step.id}")
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            selectedAnswer = -1
                            checked = false
                            hintLevel = 0
                        }) { Text("إعادة المحاولة") }
                        Button(onClick = {
                            if (stepIndex < lab.steps.lastIndex) stepIndex++ else stepIndex = 0
                            selectedAnswer = -1
                            checked = false
                            hintLevel = 0
                        }) { Text(if (stepIndex < lab.steps.lastIndex) "الخطوة التالية" else "إعادة المختبر") }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Text("ملاحظة: لا توجد أوامر قابلة للتنفيذ في هذه المختبرات. أي تكامل مستقبلي مع أدوات الجهاز أو الشبكة سيظل اختيارياً ويتطلب موافقة منفصلة قبل كل إجراء.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
    }
}
