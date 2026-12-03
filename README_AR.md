# سايبر عربي — CyberArabic

تطبيق Android تعليمي عربي للأمن السيبراني واستخدام الطرفية بشكل آمن. هذه النسخة **نموذج أولي قابل للبناء** وليست مساعداً ذكياً مكتملاً.

## ما الموجود الآن؟

- واجهة Android مبنية بـ Kotlin وJetpack Compose مع دعم RTL.
- تبويبات: المعلّم، الأكاديمية، مختبر شرح الأوامر، الإعدادات.
- شروحات تمهيدية ثابتة لبعض أوامر Linux ومفاهيم Nmap وSSH وDNS.
- لا ينفّذ التطبيق أوامر على الجهاز ولا يتصل تلقائياً بأهداف خارجية.
- لا يرفع المحادثات إلى خدمة سحابية في هذه النسخة.
- إعداد عنوان الخادم المحلي ظاهر كخيار واجهة فقط؛ **الاتصال الفعلي بنموذج llama.cpp غير منفّذ بعد**.

## ما لم يكتمل بعد؟

- نموذج لغوي محلي حقيقي وربطه عبر API.
- تحليل الصور ولقطات الشاشة.
- حفظ المحادثات والتقدم بشكل دائم.
- تكامل Termux/Kali وتنفيذ الأوامر بعد موافقة صريحة.
- اختبارات آلية واختبار على أجهزة فعلية.

لا تعتبر هذه النسخة بديلاً عن مراجعة الأوامر. لا تفحص إلا أجهزة أو شبكات تملكها أو لديك تصريح واضح لاختبارها.

## اسم المستودع المقترح

`cyber-arabic-mentor`

الرابط بعد إنشائه على حساب GitHub:

`https://github.com/khalidalbarqi20/cyber-arabic-mentor`

إذا كان اسم حسابك مختلفاً، استبدل `khalidalbarqi20` باسم حسابك في أوامر GitHub.

## أسهل طريقة: رفع المشروع وبناء APK من Termux عبر GitHub Actions

لا تحتاج Android Studio ولا Gradle مثبتاً على جهازك. تحتاج اتصال إنترنت وحساب GitHub. افتح Termux على جهاز Lenovo، ثم نفّذ الأوامر التالية بالترتيب.

### 1) تثبيت الأدوات

```bash
pkg update -y && pkg upgrade -y
pkg install git gh unzip -y
```

### 2) فك ملف ZIP

نزّل ملف `CyberArabic_GitHub_Ready.zip` إلى مجلد Download في جهازك، ثم:

```bash
termux-setup-storage
cd ~/storage/downloads
unzip CyberArabic_GitHub_Ready.zip
cd CyberArabic
```

إذا كان اسم الملف أو مكانه مختلفاً، عدّل مسار `cd` واسم ZIP بما يطابق ما لديك.

### 3) تسجيل الدخول إلى GitHub

```bash
gh auth login
```

اختر:
- GitHub.com
- HTTPS
- Login with a web browser

سيظهر رمز؛ افتح الرابط، أدخل الرمز، ووافق على الصلاحيات من GitHub.

### 4) إنشاء المستودع ورفع المشروع

```bash
git init -b main
git add .
git commit -m "Initial CyberArabic Android project"
gh repo create cyber-arabic-mentor --public --source=. --remote=origin --push
```

هذا الأمر ينشئ مستودعاً عاماً باسم `cyber-arabic-mentor` داخل الحساب الذي سجلت الدخول به، ثم يرفع الملفات. إذا تبي المستودع خاصاً، استبدل `--public` بـ `--private`.

إذا ظهرت رسالة أن المستودع موجود مسبقاً، لا تعِد إنشاءه؛ اربط المستودع الموجود أو اختر اسماً آخر. مثال للربط بمستودع موجود:

```bash
git remote add origin https://github.com/USERNAME/cyber-arabic-mentor.git
git push -u origin main
```

استبدل `USERNAME` باسم حسابك، ولا تنفّذ `git remote add` إذا كان `origin` مضافاً مسبقاً.

### 5) بناء APK

بعد الرفع، افتح صفحة المستودع على GitHub ثم:

1. ادخل تبويب **Actions**.
2. افتح سير العمل **Android APK**.
3. انتظر حتى يصبح التنفيذ أخضر (نجاح).
4. افتح تنفيذ البناء الناجح.
5. من قسم **Artifacts** نزّل `CyberArabic-debug-apk`.
6. فك ضغط الملف الذي نزل؛ ستجد `app-debug.apk`.
7. افتح APK على جهاز Android وثبّته. قد يطلب النظام السماح بالتثبيت من هذا المصدر.

البناء يعمل تلقائياً عند كل Push إلى `main`، ويمكن تشغيله يدوياً من Actions عبر **Run workflow**.

## تحديث المشروع لاحقاً من Termux

بعد تعديل الملفات داخل مجلد المشروع:

```bash
cd ~/storage/downloads/CyberArabic
git add .
git commit -m "Describe your change"
git push
```

ثم نزّل APK الجديد من أحدث تشغيل ناجح في Actions.

## البناء محلياً على كمبيوتر

يتطلب JDK 17 وAndroid SDK وGradle 8.9. من مجلد المشروع:

```bash
gradle assembleDebug
```

الناتج:

`app/build/outputs/apk/debug/app-debug.apk`

## ملاحظات أمنية وخصوصية

- لا تضع مفاتيح API أو كلمات مرور أو مفاتيح SSH في المستودع.
- المستودع العام يجعل ملفات المصدر مرئية للجميع؛ اختر `--private` إذا لا تريد ذلك.
- صلاحية الإنترنت موجودة حالياً استعداداً لربط نموذج محلي/شبكي لاحقاً، لكن هذا الإصدار لا ينفذ طلبات الشبكة من المعلّم.
- لا توجد حالياً آلية تنفيذ أوامر، لذلك مربع الموافقة في المختبر توضيحي فقط.

## بيئة البناء

- Android Gradle Plugin: 8.7.3
- Gradle: 8.9 (يثبته GitHub Actions)
- JDK: 17
- compileSdk: 35
- minSdk: 26
- Kotlin: 2.0.21
