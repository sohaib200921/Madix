# تسليم العمل: تطبيق MADIX NEXUS للأندرويد

هذا الملف لجلسة Claude التي تستلم العمل من جلسة سابقة. اقرأه كاملاً قبل أي خطوة، ونفّذه كما هو.

## 0. البداية (بالترتيب)

1. **الفرع:** ابدأ من فرع العمل الحالي، وارفع شغلك على الفرع المخصص لجلستك فقط. لا تكتب على `main`، ولا تفتح Pull Request إلا إذا طلبه المستخدم.
   ```bash
   git fetch origin sohaib/amazing-clarke-9zgc6w
   git checkout -B <فرع-جلستك> FETCH_HEAD
   ```
2. **أدوات أندرويد:** شغّل `dev/android-sdk.sh`. يحتاج أن تسمح شبكة البيئة بـ `dl.google.com` ومدراء الحزم. السكربت يكتب `android/local.properties`، وهذا الملف لا يُرفع أبداً.
3. **الخادم التجريبي:** شغّل `dev/local-server.sh setup` مرة واحدة. بعد إعادة تشغيل الحاوية يكفي `dev/local-server.sh start`. رمز دخول جديد للمالك: `dev/local-server.sh token`.
   - واجهة التطبيق: `http://127.0.0.1:8090/galaxy-net/api/app/v1` مع ترويسة `Authorization: Bearer <token>`.
   - الدخول: `owner1` / `Owner12345` على شبكة `galaxy-net`، وهي التي تحمل كل البيانات التجريبية.
   - جهاز MikroTik التجريبي اسمه «مختبر MADIX»، ويتصل بمحاكي RouterOS في `dev/ros_mock.py` على المنفذ 18728.
   - `start` يشغّل المحاكيات الأربعة أيضاً: RouterOS (18728)، والمساعد `ai_mock.py` (8099)، وGoogle `google_mock.py` (8097)، وتيليجرام `tg_mock.py` (8098، ويسجّل كل طلب في `/tmp/tg_calls.jsonl`).
   - بيانات أغنى للصفحات الجديدة: `php dev/seed-fleet.php /srv/madix` (الخطوط والروابط والمسارات والفواتير والعمولات والحوادث)، و`php dev/seed-map.php /srv/madix` (الخريطة)، و`php dev/seed-tour.php /srv/madix` (قراءات آخر يوم، وبوت تيليجرام وDrive وهميان، ورسائل SMS، وأجهزة مرقّمة). وصفحة دخول خاصة للتجربة في `dev/own-page` (تُضغط وتُرفع من «صفحتي»).
4. **تحقق أن كل شيء سليم:** تأكد أن البناء والاختبارات تنجح (القسم 4) قبل أي تعديل.
5. **التواصل:** ردّ على المستخدم بالعربي دائماً، بلهجة بسيطة ورسائل قصيرة، وأعطه تحديثاً قصيراً كل فترة.
6. **سجل التسليم:** بعد كل رفع، أضف سطراً في «سجل التسليم» آخر هذا الملف.

## 0.0 توقيع تطبيق الأندرويد (3.1.0 موقّع، و3.2.0 بانتظار موافقة المستخدم)

**3.2.0 هي التصميم الجليدي الزجاجي (رقم البناء 320).** لا توقّعها قبل أن يجرّبها المستخدم على هاتفه ويوافق:
- عنده نسخة تجربة `release/trial/Madix-Nexus-3.2.0-trial.apk`، من `./gradlew :app:assembleTrial`: سرعة النسخة النهائية وحجمها، لكن بمفتاح debug واسم حزمة آخر (`.trial`)، فتُثبَّت بجانب تطبيقه ولا تمس بياناته. مفتاح debug يتغير مع كل حاوية، فنسخة تجربة من جلسة أخرى تحتاج حذف التي قبلها.
- **ملفات خط ثمانية ليست في المستودع:** اطلب من المستخدم رفع ملف الخط مرة أخرى في كل جلسة جديدة، وضع الثلاثة في `~/.fonts/thmanyah` قبل البناء.
- بعد نشر 3.2.0 الموقّعة احذف `release/trial/`.

الملف الموقّع `release/Madix-Nexus-3.1.0.apk` على فرع `sohaib/amazing-clarke-9zgc6w`، وبصمته في README. الخطوات نفسها لكل إصدار بعده، لأن المفتاح عند المستخدم وحده:

1. **المفتاح:** ملف `.jks` يرفعه المستخدم في الجلسة. انقله إلى مجلد خارج المستودع: المستودع عام.
2. **كلمة المرور:** في متغير البيئة `MADIX_KEYSTORE_PASSWORD`، يضيفه المستخدم بنفسه من إعدادات البيئة، ولا يصل إلا إلى جلسة جديدة. لا تطلبها في المحادثة، ولا تطبعها، ولا تكتبها في أمر أو ملف. (إن كان للمفتاح كلمة ثانية: `MADIX_KEY_PASSWORD`.)
3. **البناء والتوقيع:** `dev/android-sdk.sh`، ثم في الخلفية `dev/release-apk.sh /مسار/المفتاح.jks` (نحو عشر دقائق).
   - يقف السكربت إن لم يكن هذا مفتاح النسخ المنشورة، أو كان الملف داخل المستودع، أو كانت في `android/` تعديلات غير مرفوعة. لا يصل المفتاح ولا كلمته إلى Gradle.
   - يفحص التوقيع والمحاذاة واسم الحزمة ورقم الإصدار، ثم يضع `release/Madix-Nexus-<الإصدار>.apk` مكان القديم ويحدّث جدول التحميل في README.
4. **الرفع:** `release/` و`README.md` وسطر في سجل التسليم. ثم نزّل الملف من رابط README وقارن بصمته.
5. **للمستخدم:** رابط الملف، وتذكير بحذف المتغير من إعدادات البيئة، وقائمة ما يجرّبه على هاتف حقيقي (آخر المهمة 8).

## 0.1 المتابعة على الموقع (للجلسة التالية)

**الوضع:** آخر إصدار `2.9.0` على فرع `sohaib/amazing-clarke-9zgc6w` (فيه كل ما في `claude/madix-android-3.1.0`)، وفروقه عن `2.8.0` في `dev/server-2.9.0.patch`. هذا القسم للعمل على **الموقع** (MADIX NEXUS PHP)، لا على التطبيقين. المستخدم قال إنه سيطلب «توسعات وتجميلات كبيرة» في النظام. صفحة الفني الميداني (`ops/field.php`) تُركت كما هي بطلبه: تصميمها مستقل عن النظام، والصور تُحفظ base64 في `field_reports.photo`، وتقارير الفني تظهر فوق تفاصيل المهمة.

**تجهيز الكود:**
1. `git fetch origin sohaib/amazing-clarke-9zgc6w && git checkout -B <فرع-جلستك> FETCH_HEAD`
2. `dev/local-server.sh setup` يفك حزمة `madix-nexus-vps.sh` (2.9.0) في `/srv/madix`. هذه الحزمة هي كود الموقع كاملاً بآخر تعديلاته، وقاعدة كل شبكة على النسخة 39 والمنصة على 12. المسؤول لا يُنشأ تلقائياً في التثبيت المحلي: أنشئه من صفحة إعداد المنصة أو انسخ صفاً إلى `platform_admins`.
3. لتاريخ git كامل بدل ذلك: فك حزمة المثبّت `2026.12.07-7abe4431` (نسخة `madix-nexus-vps.sh` في commit `79e9ad4`) كإيداع أساس، ثم `git am madix-web.patch` (19 إيداعاً). النتيجة تطابق حزمة 2.6.0 ملفاً بملف. الباتش يُصدَّر بـ `git format-patch --binary` لأن فيه خطوط TTF.
4. خطوات بناء المثبّت والتحقق منه ورقم الإصدار في القسم 2 («تطوير الموقع نفسه»).
5. محاكيا تيليجرام وGoogle يعملان مع `start`، و`setup` يكتب عنوانيهما في `config/config.php` المحلي (لا يُرفع هذا الملف).

**قواعد العمل التي طلبها المستخدم:**
- رد بالعربي البسيط (لهجة شامية)، رسائل قصيرة.
- «صفر مشاكل»: جرّب كل ميزة بالمحاكي والمتصفح، بالعربي والإنجليزي، على الجوال والكمبيوتر، قبل الرفع.
- أي ميزة تغيّر إعدادات أجهزة MikroTik تكون **مطفأة افتراضياً**.
- لا نصوص إرشادية داخل الواجهة. قل «أجهزة MikroTik» لا «راوتر».
- كل نص عربي جديد يحتاج سطراً في `app/Lang/en.php`. لا تضع أرقاماً داخل الجملة المترجمة، وضع أسماء المستخدم داخل `translate="no"`.
- بعد كل إصدار: أعطِ المستخدم أمر التحديث برابط مثبّت على الـ commit:
  `sudo madix update https://github.com/sohaib200921/Madix/raw/<commit>/madix-nexus-vps.sh`
- الإصدار القادم `2.9.1` للإصلاحات أو `2.10.0` للميزات الجديدة، وترحيل قاعدة الشبكة يبدأ من 40.
- ميزات 2.7.0 للشبكات خلف `Fleet::enabled()` (التفعيل التدريجي في نمط المنصة). المرحلة لا ترتبط برقم الإصدار. ميزة جديدة للشبكات تُخفى خلفه بنفس الطريقة إن كانت تجريبية.
- التصميم: `Theme::REV = 5` (القائمة ملتصقة بحافة الشاشة، والخلفية أبيض سادة افتراضياً)، و`Theme::TABS` (`page|card`، الافتراضي `page`) في `<html data-tab-style>`. JavaScript الموقع بلا تعليقات، والنسخ الإنجليزية تُولَّد بـ `php cli/i18n.php js` ثم يُحذف سطر الرأس، فيقول `php cli/i18n.php check` دائماً إن الملفات تختلف؛ قارن بلا ذلك السطر.
- الفحوص: `dev/verify-ops.php` و`dev/verify-metro.js` و`dev/verify-2.6.1.php` و`dev/check-pdf.php` و`dev/verify-metro-ui.py` (يحتاج `CHROMIUM_PATH` ومكتبة Playwright لبايثون؛ إن لم تتوفر فأجرِ فحوصه الخمسة بـ Playwright الخاص بـ Node).
- «صفر مشاكل وصفر أخطاء»، و«ممنوع تكسر أي شي شغّال»، و«صلّح المشكلة من جذرها»، و«إذا في إشي ما قدرت تجرّبه احكيلي بصراحة».

**ما لم يُجرَّب في 2.6.0 (قله للمستخدم إن سأل):**
- لا متصفح في تلك الجلسة: لم يُفحص شكل الصفحات بمتصفح حقيقي على الجوال والكمبيوتر. فُحصت من HTML وCSS والنصوص والترجمة فقط. إن توفر متصفح، افحص `/filter` و`/telegram` و`/account` و`/control` و`/whatif` بالعربي والإنجليزي، على الجوال والكمبيوتر.
- الشبكة الآمنة على RouterOS حقيقي (نوع `FWD` في DNS الثابت يحتاج RouterOS 7 حديثاً، وشكل `regexp` كما يطبعه الجهاز قد يختلف فيعيد النظام إضافته كل عشر دقائق).
- أزرار تيليجرام في التطبيق الحقيقي، وصوت غرفة التحكم وملء الشاشة وبلاطات الخريطة.
- ملاحظتان لم تُغيَّرا: المساعد الذكي يعيد تشغيل الجهاز بصلاحية `routers.control` والموقع بـ `routers.reboot`. ونص سجل النشاط «توليد N كرت من باقة <اسم>» يترجم جزءاً من اسم الباقة بالإنجليزية (من الكود القديم).

## 1. ما يريده المستخدم (قواعد ثابتة)

### المطلوب
- تطبيق أندرويد أصلي بلغة Kotlin و Jetpack Compose لنظام إدارة الشبكة MADIX NEXUS (نظام PHP).
- **لا يفتح الموقع ولا يضمّنه أبداً.** كل شيء مبني أصلياً.
- **الاستثناءات (بطلب المستخدم) روابط تفتح في متصفح الهاتف (`Launch.web`):**
  - إنشاء الحسابات من الموقع فقط. لا تسجيل داخل التطبيق؛ رابط «أنشئ حساباً» تحت بطاقة الدخول يفتح `BuildConfig.SIGNUP_URL` = `https://madix.org/signup`.
  - رابطا التذييل: «سياسة الخصوصية» `BuildConfig.PRIVACY_URL` = `https://madix.org/privacy`، و«شروط الخدمة» `BuildConfig.TERMS_URL` = `https://madix.org/terms`.
  - ما لا يعمل إلا خارج التطبيق: «نسيت كلمة المرور» (`/auth/forgot`)، وصفحة موافقة Google (رابطها من الخادم)، وتطبيق تيليجرام لربط الموظف، ومواقع مزوّدي الرسائل، وحقوق OpenStreetMap.
- **WebView واحد معزول** في `ui/screens/hotspot/PageView.kt`، لصفحة دخول Hot Spot التي رفعها المستخدم بنفسه، لا للموقع: يُعطى نص الصفحة لا رابطها، بلا شبكة ولا ملفات ولا تخزين، وسكربتات الصفحة موقوفة أثناء «تحديد بالنقر».
- **اسم المنتج يُكتب «Madix Nexus» بهذا الشكل حرفياً** (لا `MADIX NEXUS`) في كل ما يظهر للمستخدم: الدخول، حول التطبيق، ملصق السنة، واسم التطبيق في المشغّل.
- **تذييل المنتج تحت الشريط السفلي** بطلب المستخدم، سطراً واحداً حرفياً: `by Sohaib · سياسة الخصوصية · شروط الخدمة` (`DockFooter` في `ui/shell/Dock.kt`). شاشات التبويبات تترك `dockClearance()` أسفل محتواها، وتُحسب من ارتفاع الشريط كما رُسم.
- الخادم مدمج في التطبيق: `BuildConfig.SERVER_URL` = `https://madix.org` (منذ 3.0.1)، والمستخدم لا يكتب عنوان خادم. يوجد لوح مخفي لتغيير الخادم بضغطة مطوّلة على شعار شاشة الدخول.
- الدخول باسم المستخدم وكلمة المرور، وتفعيل البصمة من الإعدادات.
- كل ميزات الموقع موجودة في التطبيق، وبمستوى مثله أو أفضل.
- تصميم أنيق وسلس وغير تقليدي، مع شاشة إقلاع بسيطة.
- **الوضع الفاتح هو الافتراضي، وبشكل جميل** (اكتمل: تصميم «مخطط هندسي نهاري»، انظر «أنماط مهمة»).
- لا شيء تقليدي في التصميم.

### النصوص
- لا نصوص إرشادية أو تعليمات في الواجهة، والشكل رسمي وجميل.
- **لكن التحذيرات المهمة تبقى**، مثل: الفحص العميق للكابل يفصل المنفذ، وجهاز PoE يعيد التشغيل، وتأكيدات الحذف.

### الجودة
- صفر مشاكل: بناء بلا أخطاء ولا تحذيرات، واختبارات ناجحة، وفحص الاستيرادات غير المستخدمة، وفحص المحارف الخفية قبل كل commit (القسم 4).

### الخصوصية والأمان
- لا تُرفع هذه الملفات أبداً: `local.properties`، `signing.properties`، مفاتيح التوقيع، `config/config.php`.
- لا أسماء أشخاص حقيقية في بيانات الاختبار؛ استعمل «مدير النظام».
- لا يُكتب بريد المستخدم أو بياناته في أي مكان.
- لا تعطّل التحقق من TLS.

### Commits
- لا تكتب معرّفات النماذج في الكود أو رسائل الـ commit.
- اتبع سطور النَّسب (attribution) التي يعطيك إياها نظام جلستك.

## 2. بنية المستودع

| المسار | المحتوى |
|---|---|
| `android/` | التطبيق: حزمة `com.madixnexus.android`، minSdk 26، targetSdk 36، compileSdk 37.2، AGP 9.5.3، Kotlin 2.5.0، Compose BOM 2026.12.00 |
| `madix-mobile-api.patch` | كل تعديلات الخادم لواجهة التطبيق كسلسلة `git am` فوق حزمة المثبّت 2026.12.05-8b28fb16 (27 إيداعاً). وهي داخلة في المثبّت منذ 2026.12.07-7abe4431 |
| `madix-nexus-vps.sh` | مثبّت الخادم (آخره 2.9.0)، والحزمة مضمّنة فيه بعد السطر `__MADIX_PAYLOAD_BELOW__`. حزمته هي الخادم المعدّل كاملاً، مبنية بـ `dev/build_payload.py` |
| `madix-web.patch` | تعديلات الموقع منذ 2026-12-13 كسلسلة `git am` فوق حزمة 2026.12.07-7abe4431 (انظر «تطوير الموقع نفسه») |
| `madix-fixes.patch` | إصلاحات قديمة للموقع |
| `dev/` | أدوات التطوير: الخادم المحلي، المحاكيات (RouterOS والمساعد وتيليجرام وGoogle)، البيانات التجريبية، فحص الاستيرادات، بناء حزمة المثبّت (`build_payload.py`)، فروق كل إصدار من الخادم (`server-*.patch`)، وتوقيع ملف التطبيق (`release-apk.sh`) |
| `windows/` | تطبيق الويندوز (Compose Desktop)، وحالته في `windows/PROGRESS.md` |
| `README.md` | للمستخدم: تحميل التطبيق وتثبيته، وتحديث الخادم والرجوع عنه، والاختبارات |
| `release/` | ملف التطبيق الموقّع (`Madix-Nexus-<الإصدار>.apk`) ومثبّت الويندوز. ملف أندرويد يضعه `dev/release-apk.sh` وحده، ويحذف القديم ويحدّث جدول README بين `apk:start` و`apk:end` |

### بنية التطبيق
المسار: `android/app/src/main/java/com/madixnexus/android`

**`core/`**
- `Format.kt` فيه `Fmt`، وقواعده هي قواعد الموقع (`fmt_bytes`، `fmt_rate`، `money`) ليظهر الرقم نفسه في الاثنين:
  - `bytes` بوحدة 1024، و`bps` بوحدة 1000 وبلا كسر من 100 فأعلى، و`money` بلا كسر للعدد الصحيح وبمنزلتين لغيره، والتقريب نصف إلى أعلى (HALF_UP).
  - `int(Number?)`، `plain`، `compact`، `shortMoney`، `signed`، `ltr(s)`، `date`، `dateTime`، و`ago(s)`: «الآن»، «منذ N د»، «أمس hh:mm»...
  - `dots(...)` يجمع أجزاء السطر بـ «·» بمسافة لا تنكسر. لا تكتب `"$name · $number"` بيدك.
  - محاور الرسوم أرقام مستديرة: `nice` و`niceBytes`، و`ChartScale` في `ui/screens/ops/Reports.kt`.
- `Prose.kt`: النوع `Prose` لحقول الجمل الآتية من الخادم (للعرض فقط)؛ يمر بـ `Fmt.prose` فلا يقلب اختلاط العربي باللاتيني ترتيب الأرقام، ولو كان رقماً وحده بإشارة أو وحدة («+936»، «300 Mbps»).
- **كل كود يُكتب وحده يُعزل:** نص بلا اتجاه يُرسم باتجاه الواجهة، فيظهر `68:D7:9A` معكوساً `9A:D7:68`. لعنوان MAC أو رقم تسلسلي أو اسم مستخدم `Fmt.ltr`، ولما قد يكون عربياً `Fmt.iso`، و`Fmt.id` لـ #12، و`Fmt.device` لتاريخ يأتي من MikroTik، و`Fmt.path` لاسم ملف طويل فينكسر عند علاماته.
- `Digits.kt`: `String.latin()` و`amountInput()`. الأرقام العربية والفاصلة «٫» تتحوّل عند الكتابة، لأن الخادم يقرأ «12٫5» صفراً.
- `field/` (`FieldStore`، `FieldWork`، `FieldJob`): العمل الميداني بلا إنترنت: المهام والزيارات المنتظرة مشفّرة على الجهاز، ولكل زيارة إيصال ثابت فلا تُسجَّل مرتين، والمرفوضة لا تُعاد إلا بطلب الفني.
- `Chime.kt` صوت غرفة التحكم، و`net/Reach.kt` حالة الاتصال.
- `Json.kt` فيه `AppJson`: ignoreUnknownKeys، explicitNulls=false، coerceInputValues، isLenient.
- `Auth.kt`، `AppLock.kt`، `Biometric.kt`.
- `NightMode.kt`: يزامن الوضع الليلي للتطبيق في النظام مع الثيم (أندرويد 12+) فتطابق شاشة الإقلاع الثيم؛ النشاط فيه `configChanges` لليلي والتدوير ومقاس الشاشة، فلا يُعاد إنشاؤه ولا يضيع ما كُتب. ولغته واتجاهه وحدهما مفروضان (`arabic()` في `MainActivity.kt`): نسخ إعدادات الهاتف كلها كان يثبّت الوضع الليلي ومقاس الشاشة على حالهما عند الفتح.
- `net/Api.kt`: OkHttp مع مهلات اتصال 15 ث، وقراءة 45 ث، ومكالمة 90 ث.
  - `ApiClient.once`: كل أمر ورفع ملف يمر به وحده. أمر ضاع رده بانقطاع الشبكة يُعاد بمفتاحه نفسه، فلا يتكرر بيع ولا دفعة (`RetryKeyTest`).
- `store/SessionStore.kt`: الجلسة والثيم عبر DataStore. `ThemeMode` = System, Light, Dark, Black. وفيه شكل القائمة (`MenuStyle`) وخيارا الخريطة (`mapSatellite`، `mapLabels`).
  - `load()` يبدأ بـ `moveOldServer()`: الجلسة والبصمة المحفوظتان على خادم 3.0.0 المدمج (`OLD_SERVER`) تنتقلان إلى `BuildConfig.SERVER_URL` مع بقاء الدخول، والخادم المختار يدوياً يبقى كما هو (`core/store/SessionStoreTest`).
- `map/Tiles.kt`: بلاطات الخريطة كالموقع:
  - `MapBase`: Street (OpenStreetMap)، و Satellite (صور Esri وفوقها طبقة الحدود والأسماء)، مع نص الحقوق لكل منهما.
  - إسقاط Web Mercator (`mercX`، `mercY`، `worldPx`، `tileRange`، `fitZoom`)، والتكبير 3 إلى 19 كالموقع، و `darkTiles` لمرشح الداكن نفسه في CSS الموقع (invert ثم hue-rotate ثم brightness ثم contrast).
  - `TileStore`: ذاكرة LRU وقرص 128 ميغابايت يحفظ البلاطة أسبوعاً على الأقل، وطلب واحد لكل بلاطة، وإلغاء ما خرج من الشاشة، واتصالان على الأكثر لـ OpenStreetMap، والنسخة المحفوظة تُعرض بلا شبكة. عميله منفصل عن عميل الخادم فلا يحمل رمز الدخول، ويعرّف بالتطبيق في `User-Agent` كما تطلب سياسة OpenStreetMap. نسخته في `MadixApp.tiles`.
- `map/Heat.kt` ألوان خريطة الاستهلاك، و`map/Tilt.kt` هندسة العرض ثلاثي الأبعاد (على كاميرا الخريطة المسطّحة نفسها).
- `store/Vault.kt`: Keystore.
- `PlatformState.kt`: حالة الحساب على المنصة: شريط الاشتراك، الإعلانات وما أُغلق منها، شارتا الرسائل والدعم، والتوقف الكامل (من `ApiClient.onBlocked`).
- `Pdf.kt`: مستندات PDF أصلية بمقاس A4: `Pdf.build` للملف، `Pdf.bitmap` للمعاينة بالرسم نفسه، `Pdf.print` للطباعة (بمقاس الورق المطلوب). و `PdfCanvas` للنص العربي الملتف والأشكال والشعار. تستعمله الفواتير وطباعة التقارير (`ui/screens/ops/ReportPdf.kt`).
- `CardSheet.kt`: رسم الكروت للطباعة كما يرسمها الموقع:
  - `CardSheet`: الوحدة جزء من مئة من الملّيمتر، والخلايا من أعلى اليمين (`cell`)، و `pdf` و `pageBitmap` و `cardBitmap`، و `decode` للصور مع اتجاه EXIF (`Exif.kt`).
  - `CardPainter(context, images, logo, editable)`: النص والـ QR والشعار والصورة والمستطيل، والتصغير ليلائم العرض، واتجاه النص من أول حرف، وخطوط القص. في المصمم (`editable`) يظهر النص الفارغ بصيغته والصورة الناقصة بإطار.
  - `CardSheet.LIGATURES` (`'dlig'`): خط الموقع (IBM Plex Sans Arabic 1.1) يربط «لم» وكلمة الجلالة تلقائياً، والإصدار المضمّن 1.101 نقلها إلى الروابط الاختيارية. الفرق يغيّر عرض كلمة مثل «المجرة» نحو 20% فيغيّر التصغير.
- `QrCode.kt`: نقل لمولّد QR الذي يستعمله الموقع (`public/assets/vendor/qrcode.js`، Kazuhiko Arase، MIT): بايتات UTF-8، المستوى M، واختيار القناع بطريقة المكتبة. الرمز مطابق نقطةً بنقطة، وترخيصه في «حول التطبيق». ZXing للاختبارات فقط.

**`data/`**
- `Models.kt` و `NetModels.kt`: نماذج kotlinx-serialization.
- `Platform.kt`: نماذج ميزات المنصة (الحالة، المحادثات، التذاكر، الاشتراك، الفاتورة).
- `Print.kt`: نماذج الطباعة: `PrintInfo`، و `PrintTemplate` بحساب مقاس الكرت كالموقع وبـ `body()` للحفظ، و `CardDesign`، و `PrintSource`.
- `FleetModels.kt` (الخطوط والروابط وRADIUS والمتابعة والفواتير والعمولات)، و`MapModels.kt`، و`Metro.kt` (مسارات الشبكة).
- `Repo.kt`: كل نداءات الواجهة. للقراءة `get<T>("path", query)`، وللأوامر `act("path", body)` الذي يعيد `ActionResult`.

**`ui/`**
- `App.kt`: الـ NavHost وكل المسارات.
- `State.kt`:
  - `LocalApp` و `Throwable.friendly()`.
  - `Load(data, loading, error)` مع `.refreshing`.
  - `rememberLoader(key){}` يعيد `(State<Load<T>>, Loader<T>)`. اللودر مربوط بـ ViewModel، فالمفتاح المختلف يعني لودراً جديداً. يدعم `loader.refresh(silent)` و `loader.patch{}`.
    - `refresh(silent, done)` يحل محل قراءة جارية، و`done` يستلم رد الخادم ولو لم يتغير. `tick()` للتحديث الدوري: صامت ولا يقطع قراءة جارية.
    - `Pager.refresh(silent = true)` يعيد قراءة كل الصفحات المحمّلة، فتبقى القائمة مكانها عند الرجوع من التفاصيل.
  - `RefreshOnReturn{}`.
- `nav/Routes.kt`: مسارات آمنة النوع، و `routeFor(url)` لتحويل روابط البحث والتنبيهات إلى شاشات أصلية.
- `components/`:
  - `Scaffold.kt`:
    - `Screen(title, subtitle, actions, refreshing, onRefresh, ...){ LazyListScope }`.
    - `loaded(load, retry, skeleton, skeletonHeight){ d -> }`.
    - `rememberRunner()` يعطي `run(key, success, onUndo, onError, onDone){ ActionResult }`، و `fetch`، و `err(field)`، و `isBusy`.
    - `Stretched(min, top, bottom){}` للصفحات التي بلا قائمة: تملأ الشاشة الطويلة وتتمرّر على القصيرة. لا تضع ابناً بـ `weight` داخل عمود يتمرّر، فهو ينضغط.
    - `ownHead = true`: البطاقة الأولى تحمل العنوان (كرت، مشترك) فلا يتكرر كبيراً فوقها.
  - `Surfaces.kt`: `Glass(onClick, shape, padding, tint)`، `StatusDot`، `Tag`، `SectionTitle`، `InfoRow`، `InfoCard`، `Hairline`، `Facts`، و`Figures` (صف أرقام القسم)، و`Banner` (شريط التنبيه الوحيد في التطبيق)، و`Modifier.bubble`.
  - `Ice.kt` و`GlassPane.kt` و`GlassBar.kt`: الخلفية والزجاج، انظر «التصميم الجليدي الزجاجي» تحت.
  - `Controls.kt`: `Button(tone = Brand/Neutral/Danger/Success)`، `RoundIcon`، `Field`، `Segmented`، `Modifier.pressable`، `Modifier.chip(on)`، `Modifier.choice(on, tint)` لكل ما يُختار في نموذج، `Modifier.well` لكل حقل أو صندوق غائر (على الصفحة زجاج، وداخل البطاقة طبقة مسطحة)، `Modifier.trough` لمجرى التبويبات، و`Modifier.gleam` للأزرق اللامع.
  - `Inputs.kt`: `ChoiceRow`، `ToggleRow`، `Stepper`، `UnitField`، ووحدات `TimeUnits`/`DataUnits`/`RateUnits` مع `splitRate`/`joinRate` (10M ⇄ "10" + "M").
  - `Rows.kt`: `StatTile`، `ActionChip`، و `Status.router(c, status)`.
  - `Feedback.kt`: `Confirm`، `Sheet`، `EmptyState`، `ErrorState`، `Skeleton`.
  - `Composer.kt`: حقل الكتابة أسفل المحادثات (المساعد، المحادثات، التذاكر) مع رأس اختياري.
  - `Icons.kt`: `AppIcon` و`IconOrb` و`iconPlate`؛ كل أيقونة في لوحة تمر بها. المقاسات 12 و14 و16 و18 و20 و22 و24 و28 فقط.
  - `ChipTrack.kt`: سطر شرائح تبقى شريحته المختارة ظاهرة، و`Modifier.sideScroll(state)` و`Modifier.sideMelt(state)` لكل صف يُسحب أفقياً: يمتد إلى حافة الشاشة ويتلاشى عندها، فلا تُقص شريحة عند الهامش. لا تستعمل `bringIntoView` داخل قائمة: يحرّك الصفحة كلها ويقطع تمرير المستخدم.
  - `Reorder.kt` (`OrderSheet`): لوحة ترتيب واحدة بالسحب للباقات والأصناف والإعلانات والاختصارات.
  - أيضاً: `Charts.kt`، `SeriesChart.kt`، `Motion.kt`، `PhotoView.kt`، `Export.kt`، `Location.kt`، `Days.kt`.
- `icons/Lucide`: أيقونات Lucide بلونين: خط بسماكة 1.75 وظل داخلي 0.2. في المسار: `T` خط مع ظل، و`G` ظل وحده، و`F` مصمت. لا توجد أيقونة Navigation.
- `theme/Theme.kt`:
  - `Palette`: Dark، Black، Light. الألوان: bg, surface, surfaceHigh, stroke, text, textDim, textFaint, primary, accent, success, warning, danger, info, violet, glow.
  - `Type`: hero, display, title, heading, number, body, bodyStrong, label, caption, mono. العناوين والأرقام بخط ثمانية، والباقي IBM Plex Sans Arabic.
  - `MadixTheme(mode)` يفرض RTL، و `hex(value, fallback)`.
- `theme/Design.kt` و`theme/Looks.kt` و`screens/designs/`: مكتبة التصاميم (قسمها أدناه).
- `theme/Faces.kt`: خط ثمانية (Thmanyah Serif Display).
  - **رخصته تمنع نشر ملفه، والمستودع عام:** ملفاته الثلاثة (`ThmanyahSerifDisplay-Regular/Medium/Bold.ttf`) لا تُرفع أبداً. يعطيها المستخدم من [font.thmanyah.com](https://font.thmanyah.com/)، وتوضع في `~/.fonts/thmanyah` (أو `MADIX_FONTS`).
  - مهمة `sealFonts` تضعها في التطبيق مخلوطة، و`Faces` يفكها إلى مجلد التطبيق الخاص. من دونها يُبنى التطبيق بخط Alexandria، و`dev/release-apk.sh` يتوقف حتى لا تخرج نسخة بخط غيره.
  - ليس فيه علامة `₪`، فتُرسم من خط الجهاز. وذيل الياء ينزل تحت السطر، فارتفاع السطر الزائد كله أسفله.
- `shell/`: `Main.kt`، و`Menu.kt` القائمة الجانبية، و`Dock.kt` الشريط السفلي، و`Quick.kt` اختصارات الزر الأوسط التي يختارها المستخدم، و`QuickArc.kt` القوس الذي تنفتح عليه.
- `screens/`: admin، assistant، auth، cards، home، hotspot، more، network، ops، platform، sales، settings، subs.

### التصميم الجليدي الزجاجي (اختيار المستخدم، 2026-12-25)
كل الشاشات عليه بلا استثناء. المستخدم رفض قبله تصاميم «برموز وأفكار غريبة» وتصاميم «جداول جافة»: يريد الراقي النظيف الرسمي.
- **الخلفية** (`Ice.kt`): موجات زرقاء هادئة، صورة واحدة لكل مقاس ووضع مع نسخة مموّهة صغيرة منها. `Backdrop` في جذر `App.kt` يرسمها مرة واحدة، والمتداخل شفاف. ما يغطي الشاشة كلها (قفل، حساب موقوف) يأخذ `solid = true`.
- **الزجاج** (`GlassPane.kt`): `Modifier.glass(shape, pane, tint, shade)` يرسم النسخة المموّهة في مكانها ثم الطبقة واللمعة والحافة، فلا تمويه حي ولا بطء. الأنواع: `Card` و`Round` (دوائر وشرائح وأرقام) و`Lit` (المختار).
  - ما كان داخل زجاج أو نافذة (`LocalOnGlass`) يصير طبقة شفافة مسطحة تلقائياً.
  - `surfaceHigh` و`glass` و`stroke` و`strokeStrong` و`track` ألوان شفافة: لا تضع عليها `.copy(alpha = …)`، فهو يستبدل شفافيتها ويصير مربعاً أبيض في الداكن.
  - الوضع الأسود بلا خلفية، والزجاج فيه طبقة رمادية خفيفة.
- **الشريط السفلي** (`GlassBar.kt` و`Dock.kt`): «القاع الدائري» الذي اعتمده المستخدم، كبسولة زجاج فيها حفرة على قد زر +. هذا وحده زجاج حي: تمويه وانكسار على أندرويد 13 وأحدث، وتمويه فقط على 12، وطبقة شبه مصمتة على الأقدم.
- **اختصارات زر +** (`QuickArc.kt`، طلب المستخدم 2026-12-25): تنفتح من الزر كدائرة. كل عنصر يخرج منه دائراً حوله حتى يستقر على القوس، ومع وصول كل واحد هزة كهزة ضغط الزر، والإغلاق بلا هزات. الأماكن في `QuickArc` لأي عرض ومن 1 إلى 6 عناصر، ويحرس `QuickArcTest` الهزات وألا يلمس اسم عنصراً آخر من 320dp فما فوق.
- **النوافذ** (`Floor.kt`، و`Sheet` و`GlassDialog` و`Confirm` في `Feedback.kt`): المستخدم لا يريد تعتيماً أسود خلف النوافذ. الصفحة تتموّه بلون الخلفية ما دامت فوقها نافذة، والنافذة نفسها زجاج يشفّ عنها. ونافذة فوق نافذة تموّه السفلية أيضاً.
  - أي نافذة جديدة تكون `Sheet` أو `GlassDialog`، لا `AlertDialog` ولا `Dialog` مباشرة: فيهما `rememberWindowFloor` (يموّه كل ما تحتها، ولو فتحتها الصفحة فوق لوحة مفتوحة) و`ClearWindow` (بلا تعتيم من النظام). يحرس ذلك `GlassWindowTest`.
  - السطوح: `window` لجسم النافذة، و`hazy` لما خلفها، و`frost` لما يطفو فوق صفحة واضحة. قبل أندرويد 12 لا تمويه: لون الخلفية يغطي الصفحة، والنافذة مصمتة.
  - التنبيه الذي يظهر والنافذة مفتوحة يُعرض فيها، وينتقل إلى الصفحة حين تُغلق (`Notice.window`).
  - الزر الرئيسي أولاً ثم «إلغاء». و`Sheet` تترك مكان لوحة المفاتيح وأزرار الهاتف (`BottomSheetDefaults.modalWindowInsets`، ويحرسها `KeyboardRoomTest`).
  - التاريخ والساعة (`DateDialog` و`TimeField` و`DateTimeField` في `Inputs.kt`) بأيام التطبيق وأشهره وأرقامه أياً كانت لغة الهاتف.
- **الألوان فوق الزجاج** (كلها من `Palette`):
  - ألوان المعاني في الفاتح غامقة لتُقرأ نصاً، فلو خُففت فوق الأزرق لاتسخت. استعمل `wash(color)` لأرضية بطاقة، و`wash(color, chip = true)` لوسم أو قطعة صغيرة، و`mark(color)` لشريط أو حلقة أو نقطة أو خط رسم. لا يُكتب بـ `mark`.
  - `ink(color, least)` للون من البيانات (فئة، موقع) حين يصير كلمة أو أيقونة: يغمّقه أو يفتّحه حتى يُقرأ.
  - `pin(color)` لعلامة الخريطة التي فوقها أيقونة بيضاء: واحد في الوضعين. و`over(color)` للكتابة أو العلامة فوق لون مصمت: أزرق الداكن باهت، فالأبيض لا يُرى عليه. و`BadgeRed` لشارة العدد.
  - `Faded` شفافية الصف المتوقف أو الملغى، و`Tag` على الصفحة نفسها حبة زجاج وعلى البطاقة لون مسطح.
  - `down` و`up` لخطي التنزيل والرفع، و`series` لسلاسل الرسم بترتيبها، و`heat(f)` لخريطة الذروة. اختيرت لتتمايز لضعيف تمييز الألوان أيضاً، فلا تستعمل `primary` مع `violet` في رسم واحد.
- **لا أشرطة ملوّنة على جوانب البطاقات:** البطاقة كلها تأخذ `tint` لما يحتاج انتباهاً (`accent` في `ListRow`)، والباقي وسوم.
- **صفحة الدخول** (`screens/auth/Login.kt`): أُزيل مشهد المدينة القديم. الشعار فوق الخلفية وتحته بطاقة زجاجية واحدة تتبدل خطواتها بداخلها (الدخول، والشبكة، ورمز التحقق)، وبالعرض الشعار في جهة والبطاقة في الأخرى.
- **القائمة الجانبية** (`Menu.kt`): كقائمة الموقع، كل قسم رئيسي يفتح أقسامه بفروع. تُفتح من تبويب «القائمة» في الشريط. زر ☰ العائم أعلى الشاشات (3.0.1) أزيل مع هذا التصميم.

### مكتبة التصاميم والفيروزي (طلب المستخدم، 2026-12-25)
قسم في القائمة اسمه «مكتبة التصاميم»، فيه الآن تصميمان: **الجليدي** (الأصلي، يبقى كما هو بالضبط) و**الفيروزي**. المستخدم سيختار تصاميم أخرى ليضيفها، فإضافة تصميم يجب أن تبقى سهلة.
- **التصميم** (`ui/theme/Design.kt`): لكل تصميم ألوانه للفاتح والداكن والأسود، و`Skin` لما فوق الألوان (لون الأزرار، زر +، رسم الرئيسية، ونوع الأسطح).
  - `Skin.solid` يجعل الأسطح مصمتة بظل ناعم بدل الزجاج، والشريط السفلي معها بالشكل نفسه («القاع الدائري») لكن غير زجاجي، كما طلب المستخدم للفيروزي. الخلفية خلف النوافذ تتموّه في كل التصاميم.
  - `Board` لتصميم له ترتيب خاص في الرئيسية والكروت (`HomeBoard.kt` و`PackTiles.kt`): بطاقة متصلين ملوّنة، وبطاقات باقات ملوّنة (`RichCard`). وبلا `Board` يبقى ترتيب الجليدي.
- **إضافة تصميم:** لوحات ألوانه الثلاث و`Skin` في `Design.kt`، ثم سطر في `Designs.all`. ولشاشة الإقلاع لون في `values` و`values-night` ونمط `Theme.Madix.Splash.<اسم>` في `values` و`values-v31`. المكتبة والإعدادات والقائمة تعرضه وحدها، ويظهر معه «جديد» حتى يراه المستخدم.
- **الاختيار** (`ui/theme/Looks.kt`): لكل وضع تصميمه (`design` و`designNight` في `SessionStore`). `Looked` في `MainActivity` يعرض المختار أو ما يجرّبه المستخدم. كل تبديل يمر من `Looks` فينفتح الشكل الجديد من مكان اللمس فوق صورة للشاشة القديمة (`LookStage`)؛ وإن تعذّر تصوير الشاشة يتبدل بلا انتقال.
  - «تجربة» تعرض التصميم على التطبيق كله ولا تحفظ شيئاً، ومعها شريط صغير يُسحب (`TrialPill`). «اعتماد» يحفظ للوضعين، ومعه «تراجع». من اعتمد تصميماً وهو يعاينه داكناً ينتقل تطبيقه إلى الداكن، إلا من اختار «تلقائي».
- **المعاينة** (`ui/screens/designs/DesignPhone.kt`): الشاشات الحقيقية ببيانات المستخدم داخل هاتف مصغّر، لا صور. تُقاس بمقاس الشاشة كله ثم تُصغَّر. `LocalStill` يوقف فيها التحديث الدوري والحركة التي لا تنتهي: أي شاشة تبويب جديدة فيها حلقة تحديث تفحصه.
- **مسحات اللون على السطح المصمت الداكن** (`Palette.wash`): قليل من الأحمر أو الذهبي أو البنفسجي فوق سطح فيروزي يصير رمادياً متسخاً، فتُستعمل درجته الغامقة بقدر أكبر. تصميم داكن جديد بسطح ملوّن يستفيد منها كما هي.
- **الصور:** `TOUR_DESIGN=teal` يصوّر الجولة نفسها بتصميم آخر في مجلد `light-teal` و`dark-teal`. بعد أي تعديل على الأسطح أو الألوان المشتركة قارن صور الجليدي بما قبلها: لا يتغير.

### أنماط مهمة
- **تصميم وحدة جديدة:** الوحدة تُفتح من «المزيد» في `more/More.kt` بالشرط `s.can("<perm>") && s.has("<feature>")`.
  - مفاتيح الميزات تأتي من `MobileController::FEATURES` في الخادم.
  - الصلاحيات هي صلاحيات الموقع نفسها.
- **لوحات داخلية:** `Panel(icon, title, trailing){}` موجودة في `screens/cards/Generate.kt`.
- **أدوات إدارة الكروت** في `screens/cards/AdminKit.kt`: `CouponShape(at)` شكل التذكرة بثقبين جانبيين، `ColorSwatches`، `MultiChip`، `RouterScope` (كل أجهزة MikroTik أو أجهزة محددة)، و `seconds()`/`bytes()` لمعاينة الحدود. وفي `Categories.kt`: `CategoryTicket` (تُستعمل للمعاينة الحية في النموذج)، وفي `Import.kt`: `ShortFields` لخيارات الأرقام المختصرة.
- **نماذج قابلة للاختبار:** كل ViewModel نموذج في إدارة الكروت فيه `fill(values)` و `body()`؛ الشاشة ترسل `vm.body()`، واختبار `data/CardAdminFlowTest` يرسل الشيء نفسه للخادم المحلي ويتحقق أن الحفظ دون تعديل لا يغيّر أي قيمة.
- **رفع الملفات:** `ApiClient.upload(path, fields, Upload(field, name, mime, bytes))` بـ multipart، واختيار الملف بـ `ActivityResultContracts.OpenDocument` (مثال: `screens/cards/Import.kt`، حد 10 ميغابايت كالخادم).
- **مساعدات حزمة network الداخلية:** `DotLabel`، `CodeBox`، `matches()`.
- **الوضع الفاتح:** هو الافتراضي. كل لون من `Theme.c`، ولا ألوان مكتوبة يدوياً إلا ما يخص الداكن داخل `if (c.dark)`. البطاقات `Glass` تأخذ الظل والحافة تلقائياً.
- **النص العربي:** لا `letterSpacing` سالب في أي نمط؛ minikin لا يطبّقه على العربية المتصلة لكن Compose يحسبه في العرض فتنكسر الكلمة («الشبك» ثم «ة»). يحرسه `TypeTest`. للأرقام والعناوين التي قد تطول استعمل `autoSize = TextAutoSize.StepBased(...)` بدل القص.
- **الأزرار العائمة:** داخل `ActionBar` يعطي `LocalAfloat` الزر أرضية مصمتة، فلا يبين النص من خلفه.
- **حقلان في سطر:** `FieldPair({…},{…})` يصيران فوق بعضهما على الهاتف، وكذلك زران باسمين طويلين. و`Grid(even = true)` يسوّي ارتفاع بلاطات الصف (ليس لما فيه شرائح تلتف). والسر المحفوظ (رمز بوت، مفتاح مزوّد) يظهر نقاطاً مع إزالة عبر `SavedSecret`.
- **الخريطة** (`screens/network/Map.kt`):
  - `Camera`: المركز بإحداثيات Mercator والتكبير، ويُحفظ مع تدوير الشاشة. كل الرسم على `Canvas` واحد بترتيب الموقع: البلاطات (مكان الناقصة يُرسم من الأب أو الأبناء)، ثم الروابط بألوانها، ثم العلامات، ثم الأسماء دون تراكب (تحت العلامة، وإلا فوقها).
  - الإيماءات: سحب وقرص مع دفع، ونقرتان للتكبير، والضغط يختار أعلى علامة كالموقع ثم الاسم ثم الأقرب.
  - الجهاز الذي بلا إحداثيات خاصة يُرسم فوق موقعه بلا اسم، ويُوصل إليه من بطاقة الموقع، ومن بطاقته إلى الموقع.
  - الرسم في `MapDraw.kt` (`MapStage`: `covered`، `middle`، `frame`، و`cover(on)` لإخراج الشبكة من تحت البطاقة)، والأدوات والنوافذ في `MapTools.kt`، والعرض ثلاثي الأبعاد في `MapSpace.kt` (`MapCamera.lean`). على هاتف بالعرض تقف البطاقة بجانب الخريطة (`MapStage.low`).
  - البلاطات من `LocalTiles` إن وُجد، وإلا `MadixApp.tiles`. الاختبارات والجولة تعطيها `ui/shots/FakeTiles.kt`: بلاطات مولّدة بلا شبكة بإحداثيات العالم نفسها.

## 3. واجهة الخادم للتطبيق (PHP)

### الشيفرة والقواعد
- الشيفرة في `/srv/madix`، وهي مستودع git: commit الأساس ثم commits التعديلات.
- **من أي حزمة يبدأ `/srv/madix`:**
  - `dev/local-server.sh setup` يفك حزمة المثبّت الحالي، وفيها واجهة التطبيق كاملة، فلا يطبّق الباتش. هذا يكفي لتطوير التطبيق واختباراته.
  - لتعديل الخادم نفسه ابدأ من حزمة 2026.12.05-8b28fb16، حتى يبقى تاريخ `/srv/madix` هو سلسلة الباتش، ويعمل أمر التصدير أدناه كما هو:
    ```bash
    git show a511bbefd95adf461f5af65c72d51479bb8db86a:madix-nexus-vps.sh > /tmp/madix-base.sh
    MADIX_INSTALLER=/tmp/madix-base.sh dev/local-server.sh setup
    ```
- المسارات تحت `/{slug}/api/app/v1` في `app/routes.php`، كتلة «تطبيق الجوال».
- تسجيل مسار: `$r->get($v . '/x', [Controller::class, 'm'], $app('perm'))`.
- ردود القراءة: `json_response([...])`.
- الأوامر تعيد عبر `Router::forApp` الشكل `{ok, message, redirect, undo?, level?}`، والأخطاء 422 مع `errors`.
- أعِد استعمال متحكمات الموقع حيث أمكن، مثل `CableController`.

### بعد أي تعديل على الخادم
1. سجّل التعديل كـ commit في `/srv/madix`.
2. أعد تصدير الباتش:
   ```bash
   base=$(git -C /srv/madix rev-list --max-parents=0 HEAD)
   git -C /srv/madix format-patch --stdout "$base"..HEAD > madix-mobile-api.patch
   ```
3. تأكد أنه ينطبق نظيفاً على نسخة جديدة من حزمة 2026.12.05-8b28fb16 (`/tmp/madix-base.sh` من الأعلى). المثبّت الحالي فيه الباتش أصلاً، فلا يصلح لهذا الفحص:
   ```bash
   MADIX_INSTALLER=/tmp/madix-base.sh MADIX_DIR=/srv/madix-t MADIX_PORT=8091 MADIX_DB=mnxt MADIX_STATE=/srv/madix-t-state dev/local-server.sh setup
   ```
   بعد التأكد احذف النسخة: أوقف الخادم على 8091 (`pkill -f "php -S 127.0.0.1:8091"`)، واحذف قواعد `mnxt_*`، واحذف `/srv/madix-t` و`/srv/madix-t-state`.
4. أعد بناء المثبّت من `/srv/madix`، ثم تحقق منه كما في المهمة 7 (فك الحزمة، ومطابقة الملفات، و`php -l`، وتثبيت جديد على 8091):
   ```bash
   W=$(mktemp -d) && mkdir "$W/tree"
   git -C /srv/madix archive HEAD | tar -x -C "$W/tree" && rm -f "$W/tree/config/config.php"
   ver=$(sed -n "s/^define('APP_VERSION', '\([0-9][0-9.]*\)');.*/\1/p" /srv/madix/app/bootstrap.php)   # منذ 2.4.0: رقم الإصدار من APP_VERSION
   echo "$ver" > "$W/tree/RELEASE"
   python3 dev/build_payload.py "$W/tree" "$W/payload.tgz"
   sum=$(sha256sum "$W/payload.tgz" | cut -c1-64)
   L=$(grep -n '^__MADIX_PAYLOAD_BELOW__$' madix-nexus-vps.sh | cut -d: -f1)
   { head -n "$L" madix-nexus-vps.sh | sed -e "12s/.*/MADIX_VERSION=\"$ver\"/" -e "13s/.*/PAYLOAD_SHA256=\"$sum\"/"; base64 -w 76 "$W/payload.tgz"; } > "$W/installer.sh"
   bash -n "$W/installer.sh" && cp "$W/installer.sh" madix-nexus-vps.sh
   ```
   هذه الخطوات أعادت بناء مثبّت 2026.12.07-7abe4431 بايتاً ببايت (قبل سطر `RELEASE`). والسطران 12 و13 هما `MADIX_VERSION` و`PAYLOAD_SHA256`.
   - ملف `RELEASE` في جذر الحزمة يحمل الإصدار نفسه، والمثبّت ينسخه إلى مجلد التطبيق. `APP_RELEASE` في `app/bootstrap.php` يقرؤه، ويرجع إلى `APP_VERSION` إن غاب (كما في `/srv/madix` المحلي).
   - **منذ 2.4.0 الإصدار رقم بسيط** بطلب المستخدم: `APP_VERSION` هو المصدر الوحيد، ومنه `RELEASE` و`MADIX_VERSION` في المثبّت و`deploy/vps/build.sh`. ارفعه في كل إصدار (الإصلاح يرفع الرقم الأخير، والميزات الجديدة ترفع الأوسط). المثبّتات حتى `2026.12.14-83d8bc5a` كانت بصيغة التاريخ والرمز. `MADIX_VERSION` للعرض فقط (سجل المثبّت و`madix status` و`agent.php`)، ولا مقارنة عليه.

### تطوير الموقع نفسه (منذ 2026-12-13)
- المستخدم يعطي طلبات الموقع خطوة خطوة. ابدأ `/srv/madix` من المثبّت الحالي (`dev/local-server.sh setup`)، ثم طبّق تعديلات الموقع: `git -C /srv/madix am < madix-web.patch`.
- `madix-web.patch`: سلسلة إيداعات الموقع فوق حزمة 2026.12.07-7abe4431. بعد كل تعديل: commit في `/srv/madix`، ثم `git -C /srv/madix format-patch --stdout <أساس-7abe4431>..HEAD > madix-web.patch`، ثم أعد بناء المثبّت (الخطوة 4 في الأعلى) وحدّث الإصدار في README.
- لتجربة تيليجرام وبوابة الرسائل محلياً: `config/config.php` يقبل `'telegram' => ['api_base' => ...]` و `'sms' => ['api_base' => ...]` لمحاكٍ محلي (لا يُرفع هذا الملف).
- **2026-12-13 (`2026.12.13-acccc8ec`):** رمز بوت تيليجرام مخفي كمفتاح الرسائل (`TelegramController::SECRETS`، والتطبيق يستلمه فارغاً مع `saved`)، والتنبيه الفوري للانقطاع (`app/Services/OutageAlerts.php`، يعمل من `CronService` كل دقيقة، وإعداداته في صفحة إعدادات الانقطاعات، والتطبيق لا يرسل حقوله فلا يغيّرها لأنها لا تُحفظ إلا مع `alert_form`). ترحيل 27: `routers.alert_down_since` و `alert_escalated_at`.
- **2026-12-13 (`2026.12.13-393b7667`):** مراقبة جودة الروابط: `app/Services/LinkMonitor.php` (يعمل من `CronService` كل دقيقة لما يوجد رابط مفعّل، ويقيس كل رابط حسب `links.interval`)، و`LinkController` وواجهات `app/Views/links/`، وقسم في صفحة البرج. القراءة من `Gateway::wirelessClients()` (جدول التسجيل لـ wireless ثم wifi ثم wifiwave2) و`Gateway::pingStats()`. التنبيه يستعمل مستلمي `OutageAlerts::recipients()` و`OutageAlerts::send()`، وإعداداته `link_alert.*`. ترحيل 28: جدولا `link_monitors` و`link_samples`. محاكي RouterOS (`dev/ros_mock.py`) فيه جدول تسجيل لاسلكي و ping بقيم تُضبط من ملف `/srv/madix-dev/ros_mock_links.json` (`{"signal": {MAC: dBm}, "ping": {عنوان: {"rtt": ms, "loss": %}}}`) لتجربة التراجع.
- **2026-12-13 (`2026.12.13-49ff17c8`):**
  - **النسخ على Google Drive:** `app/Services/GoogleDrive.php` و`GoogleDriveController`.
    - OAuth بصلاحية `drive.file`.
    - بيانات التطبيق: `gdrive.client_id/client_secret` في إعدادات المنصة (مختومة بـ `Platform::seal`)، أو في إعدادات الشبكة في التثبيت المنفرد.
    - رابط العودة واحد للمنصة: `/api/google/callback`. `google` ليس من `Platform::RESERVED`، فلا يصلح مساراً في الجذر.
    - الحالة `slug.nonce`، تُتحقق داخل قاعدة الشبكة.
    - إعدادات الشبكة `gdrive.*`، ورمز التحديث مشفّر.
    - يعمل من `CronService` بعد الصيانة اليومية: `GoogleDrive::tick()`.
    - رمز الوصول المؤقت مخزّن حسب بصمة رمز التحديث، لأن مهمة المنصة تمر على كل الشبكات في عملية واحدة.
    - `BackupService::restoreFull()` للاستعادة من ملف ومن Drive. يحفظ صفوف `gdrive.%` ويعيدها بعد الاستعادة.
    - للتجربة محلياً: `config/config.php` يقبل `'google' => ['oauth_base','token_base','api_base','upload_base']` لمحاكٍ محلي.
  - **التقارير الذكية:** نوع `smart` في `ReportController`، وهو أول نوع.
    - الفترة الافتراضية «هذا الشهر».
    - المقارنة بالشهر الماضي بنفس عدد الأيام، أو بفترة سابقة بالطول نفسه.
    - `insights` تُصاغ باللغة الحالية (`Lang::pick`)، لذلك مفتاح التخزين المؤقت للنوع `smart` فيه اللغة. تظهر في `reports/index.php` و`print.php`.
  - **القائمة الجانبية:** بطاقة المستخدم مع الخروج في `partials/sidebar.php`، وقواعد CSS في آخر `app.css`.
  - `I18n` يقبل `Drive` ضمن الكلمات اللاتينية في المقطع.
- **2026-12-14 (`2026.12.14-b25f51ca`):**
  - **الرسائل النصية مثل الكاشير** (إيداع `SMS like Madix Cashier`):
    - `app/Support/Countries.php` (الدول ومفاتيح الاتصال)، و`app/Services/SmsProviders.php` (المزودون وحقولهم ودولهم)، و`app/Services/SmsGateway.php` (الإرسال وصيغ الأرقام والدفعات).
    - إعدادات `sms.country` و`sms.provider` و`sms.enabled`. TweetSMS لفلسطين بمفاتيحه القديمة `sms.api_key` و`sms.sender`، فالإعدادات القديمة تعمل كما هي.
    - `SmsService::enabled()` يوقف كل الإرسال. `OutageAlerts::send()` (ومعه `LinkMonitor`) يرسل عبر `SmsService::queue/process`، فتظهر الرسالة في سجل الرسائل وتمر عبر `SmsGateway`.
    - التبويبات في `partials/sms-tabs.php`، والقوالب في `sms/templates.php`.
    - `PlatformSms::send($phone, $text, $kind, $tenant, $logBody)`: مع `$kind` تُسجَّل الرسالة في `platform_sms` كما يعرضها سجل المسؤول. رموز التحقق تُسجَّل مخفية.
    - التذييل أزيل من `layouts/split.php`، ورابط الكاشير في `partials/madix-credit.php`.
  - **RADIUS (User Manager):** `app/Services/Radius.php` و`RadiusController` و`app/Views/radius/index.php`، وصلاحية `radius.manage`.
    - ترحيل 29: أعمدة `routers.radius_*` (`radius_mode` للجهاز المربوط، و`radius_backup` لإعداداته الأصلية)، وجدول `radius_users` (لكل كرت أو مشترك أو ملف: اسمه في User Manager، وبصمة خصائصه `hash`، وبصمة حدوده `phash`، والعدادات).
    - إعدادات `radius.*` في `Settings`. كلمة السر المشتركة مشفّرة بـ `Crypto`.
    - الربط: `Radius::applyServer()` على السيرفر (`/user-manager` و`/user-manager/router`)، و`applyNas()` على كل جهاز (`/radius` و`/radius/incoming` وملفات الهوتسبوت و`/ppp/aaa`). `detachNas()` يعيد النسخة المحفوظة. كل ما يضيفه النظام عليه التعليق `madix-radius`.
    - الحسابات: ملف مشترك `mx-c<فئة>` و`mx-p<باقة>`، وملف خاص `mx-k<كرت>` إن كان للكرت إضافات أو استهلاك سابق، حدوده = `CardRules::remaining`. الخصائص `Mikrotik-Rate-Limit` و`Mikrotik-Group` و`Framed-IP-Address`.
    - الربط مع الموجود: `Provisioner::provisionCard/provisionSubscriber/removeSubscriber` تحوّل الجهاز المربوط إلى `Radius` (وتعود إلى الحساب المحلي عند انقطاع السيرفر إن كان `radius.fallback=local`). `CardService` و`Enforcer` و`UsageGuard` و`RouterTasks` تنادي `Radius::cardsChanged()`. `CardUsage::recompute` يجمع `card_routers` و`radius_users`.
    - المهمة المجدولة: `Radius::tick()` من `CronService` (الفحص، ثم الصحة والتشغيل المحلي المؤقت، ثم `reconcile` و`syncUsage` و`enforceAllowed` ونقل الحسابات المحلية).
    - محاكي RouterOS (`dev/ros_mock.py`) صار فيه `/radius` و`/radius/incoming` و`/ppp/aaa` وقوائم `/user-manager` مع `user/monitor`، والقوائم المفردة (singleton) تقبل `set` بلا `.id`، ويرفض الاسم المكرر في User Manager كالجهاز الحقيقي.
    - لم يُجرَّب على RouterOS وUser Manager حقيقيين.
  - **رقم الإصدار:** `APP_RELEASE` (من ملف `RELEASE`) في القائمة الجانبية وصفحة المسؤول، ومفتاح `Cache` يتغير معه، فيُبطل التخزين المؤقت مع كل تحديث.
  - **`I18n`:** لا يترجم عنصراً عليه `translate="no"` (بلا عنصر من نوعه بداخله) ولا الخاصية `data-body`. استعمله لنص يكتبه المستخدم أو يُرسل كما هو (نص الرسائل والقوالب). `RADIUS` و`User Manager` ضمن الكلمات اللاتينية في المقطع.
- **2026-12-14 (`2026.12.14-83d8bc5a`):**
  - **تصميم «الفيروز» (`lagoon`):** آخر `Theme::PRESETS`. خياران جديدان في `Theme::CHOICES`: `nav_style=filled` و`sidebar_head` (`plain|stats`)، ويظهر الثاني في `<html data-sidebar-head>`. كل تصميم في `PRESETS` يحمل `sidebar_head` لأن `matchPreset` يقارن حقول التصميم وحده.
    - البطاقة في `partials/sidebar.php` (`.sidebar-card` و`[data-nav-stats]`)، وأرقامها من `app/Services/NavStats.php` بنطاق أجهزة الموظف (`Auth::routerScope`)، وتُخفى حسب الصلاحية. التحديث كل 30 ثانية عبر المزوّد `navstats` في `LiveController` و`SN.live` في `app.js`.
    - المعاينة في `admin/design-preview.php` بأرقام ثابتة وبلا `data-nav-stats`، فلا استطلاع داخل صفحة التصاميم.
    - قواعد CSS في آخر `app.css`. لون الشعار في البطاقة وفي `.topbar-brand` من `--primary` لهذا التصميم فقط.
    - تعطيل ربط «لم» في الخط (`rlig`) يكسر «لا» في خطوط أخرى، فلم يُطبَّق.
  - **ترتيب لوحة التحكم بالضغط المطوّل:** زر `data-dash-edit` أزيل من `dashboard/index.php` و`admin/dashboard.php`، ومكانه زر مخفي `data-dash-home` (يظهر عند التركيز) يحمل روابط الحفظ والأصل.
    - `app.js`: ضغط 450ms دون حركة أكثر من 8px يحمّل `dash-edit.js` وينادي `SNDash.press`. البطاقات `draggable=false`، وقائمة الرابط ممنوعة أثناء الضغط والترتيب.
    - `dash-edit.js`: السحب يُتابع على المستند بـ `pointerId`. البطاقة تحت المؤشر تُعرف بموضعها في التخطيط دون إزاحة الحركة (`slot()`)، وبعد التبديل لا تبديل عكسي حتى يغادر المؤشر البطاقة (`lock`). الحفظ تلقائي متسلسل، و Esc يخرج ويعيد التركيز إلى الزر المخفي. `SNDash.form` لصفحة التصاميم كما هو.
    - JavaScript الموقع بلا تعليقات (كالحزمة الأصلية)، والنسخة الإنجليزية في `public/assets/js/i18n/en/` تُولَّد بـ `php cli/i18n.php js`. هذا الأمر يعيد توليد كل الملفات (36) بسطر رأس جديد: أبقِ الملفات التي تغيّر مصدرها فقط، واحذف منها سطر الرأس، وأرجع الباقي بـ `git checkout`.
  - **الدخول ثلاثة أيام:** `Session::LIFETIME` (ملف تعريف الارتباط و`gc_maxlifetime` وتنظيف ملفات الجلسات). `Auth` يحفظ `login_at` ويُخرج بعد ثلاثة أيام منه، ومهلة الخمول من `security.idle_minutes` (افتراضياً 4320، وحدها الأقصى). `AdminAuth` مثله بـ `admin_at`. الجلسة القديمة بلا وقت دخول تُحسب من أول طلب بعد التحديث. ترحيل 30 يرفع المهلة المحفوظة إن كانت 120 أو أكثر.

- **2.4.0 (أول إصدار برقم بسيط):**
  - **القائمة الجانبية الجديدة على كل التصاميم:** مراجعة التصميم `Theme::REV = 3`؛ ما حُفظ قبلها يُفرض عليه `nav_style=filled` و`sidebar_head=stats` و`nav_layout=sections` حتى يحفظ المسؤول صفحة التصاميم. كل تصميم في `PRESETS` يحمل الثلاثة. الخيار الجديد `nav_layout` (`full|sections`) في `CHOICES` و`<html data-nav-layout>`.
    - `partials/sidebar.php`: مع `sections` تنقسم «الشبكة»: الأساسية بالترتيب `/routers` و`/sessions` و`/links` و`/sites` و`/radius`، والباقي قسم «أدوات الشبكة». كل قسم آخر صف `nav-dept` (زر `data-nav-toggle`) بعدد صفحاته، ونقطة `nav-dept-dot` إن كان فيه تنبيه، ويفتح وحده إن كانت فيه الصفحة الحالية. القسم ذو الصفحة الواحدة رابط مباشر، والاسم الآخر في `data-nav-keys` للبحث.
    - شارات حيّة في القائمة: `data-nav-live="down"` (المنقطع) و`data-nav-live="online"`، يحدّثها مزوّد `navstats` حتى بلا بطاقة الأرقام.
    - البحث (`partials/nav-search.php` مع `slash`) والمفتاح «/» في `app.js`، لا يعمل داخل حقل أو نافذة مفتوحة.
    - أسفل القائمة `sidebar-foot is-row`: المستخدم و`ver-chip` (`APP_RELEASE`) وزر الخروج. عرض القائمة 300px مع `sections`.
  - **البطاقات الحديثة:** `Theme::DASH_CARDS` (`modern|classic`، الافتراضي `modern`). مجموعة `tiles` في `DashLayout` (الشبكة: online وtraffic وcards وrouters وsubs وmoney؛ المسؤول: accounts وonline وrevenue)، و`sanitize` يُبقي المجموعات الغائبة عن الصفحة. `[data-dash-live]` في `app.js` يحدّث أرقامها من مزوّد `dashboard`. الشبكة `grid-auto-flow:row dense` فلا فراغات بعد الترتيب. فواصل الأعمدة خطوط مستقيمة (`::before`).
  - **لون شريط المتصفح:** `Brand::barColor()` (اللون الرئيسي للوحة الألوان) في `theme-color` و`manifest`، و`syncBar()` في `app.js` يبدّله بلون الخلفية في الداكن و`#000000` في الأسود.
  - **صفحة الهبوط:** `landing.follow_design` (افتراضياً 1). عند 0 يطبع `layouts/landing.php` متغيرات `Theme::base()` (القيم الافتراضية) بدل التصميم المختار.
  - **وضوح النص:** كل قاعدة قص بـ «…» (`nowrap` و`overflow:hidden` و`ellipsis`، 31 قاعدة وأربع أخرى) صار معها `overflow-x:clip;overflow-y:visible` و`min-width:0`، فلا تُقص الأحرف عمودياً (الخط الإنجليزي أطول من سطره). الأسماء (الشبكة والمستخدم) عليها `translate="no"`. فحص آلي لكل الصفحات (القص والصور المنخفضة الدقة) نجح.

- **2.4.1:**
  - **الزوايا:** القيم في `Theme::RADIUS_PX` (الصغير والعادي والكبير والأصغر ومعامل `--radius-k`)، و`Theme::radiusVars()` يطبعها في `#theme-vars` وفي صفحة التصاميم. «حادّة» 4/6/8 بمعامل .5، «متوسطة» 10/12/16 بمعامل 1، «دائرية» 14/18/22 بمعامل 1.4. في `app.css` قيمة `--radius-k:1` افتراضية، ونصف أقطار الأزرار والحقول `--control-radius*` لها حد أدنى بـ `max()`. كل زاوية ثابتة في الواجهة صارت `calc(Npx * var(--radius-k, 1))` أو متغيراً، ومنها `.dropdown-item` و`.btn-xs` و`.input-group` و`.segmented label` و`.dtile-ic` و`.net-mark` والدرج الجانبي على الجوال وملفات `pages/*.css` و`document.css` والأنماط المضمّنة في الصفحات. بقيت ثابتة عمداً: رسوم الأجهزة (`.hp-phone` و`.auth-device`)، ومصغّرات التصاميم الجاهزة (`dz-mini`)، ومؤشرات الخطوط. فحص الزوايا بين «حادّة» و«دائرية» على 24 صفحة لم يجد زاوية ثابتة غيرها.
  - **صفحة التصاميم معاينة حيّة لنفسها:** `design.js` يضع خصائص `<html>` (`data-radius` و`data-buttons` و`data-density` و`data-skin` وغيرها، عدا `sidebar_head` و`nav_layout` لأنهما يحتاجان ترميز الخادم) ومتغيرات الزوايا فوراً عند أي تغيير. بعد تحميل إطار المعاينة ينسخ منه `#theme-vars` (اللون والخط؛ خطوط كل التصاميم معرّفة في الصفحة بوزنين) و`fx-blur`. التغيير يُكشف بمقارنة الحقول بـ `defaultChecked` و`defaultValue` (لا يخدعه استرجاع المتصفح للنموذج). الشريط `[data-dz-dock]` يظهر حين توجد تغييرات وزر التطبيق `[data-dz-apply]` خارج الشاشة (`IntersectionObserver`)، و«تراجع» يعيد القيم المحفوظة والصفحة. إطار المعاينة بلا `loading="lazy"` ليُحمَّل وهو خارج الشاشة.
  - **أطراف القائمة:** قناع تدرّج على `.sidebar-nav` بطول `--nav-fade-t` (58px) و`--nav-fade-b` (64px)، متغيران مسجّلان بـ `@property` فينتقلان بنعومة، و`::before`/`::after` على `.sidebar-body` طبقة `backdrop-filter: blur(3px)` بقناع. ألوان الظلال القديمة ملغاة بقاعدة `[data-sidebar-style]` لأنها كانت أعلى خصوصية.
  - **فروع الأقسام:** `<i class="nav-branch">` في روابط القسم (المعامل الرابع لـ `$navLink`). `::after` الخط الرئيسي بطول الرابط كاملاً (عدا الأخير)، و`::before` الفرع المنحني. المقاسات `--tree-start` و`--tree-w` و`--tree-top` محسوبة لكل كثافة من مركز أيقونة القسم، والانحناء يتبع `--radius-k`.
  - **لون صفحة الهبوط:** `landing.palette` (افتراضياً `royal` = الأصلي). `Landing::paletteCss()` حين يكون `follow_design` متوقفاً واللون غير الأصلي: `--brand-2` مزيج من درجتي اللون نفسه (45% الفاتحة)، و`--lp-hl` و`--p3` من اللون نفسه بدل الوردي.

- **2.4.2:**
  - **العملة بالحروف العربية:** `I18n::ABBR` يطابق اختصاراً منقوطاً من حرف أو حرفين عربيين في كل جزء (`ر.س` و`د.أ` و`ج.م`). في `I18n::segment()`، قبل الترجمة كلمة كلمة، يُحجز الاختصار كما كُتب (أو بترجمته إن كان في القاموس) بالعلامات `\u{E000}n\u{E001}` نفسها التي تحجز العبارات المختلطة. قبلها كانت الحروف المفردة تُترجم وحدها («س» = h و«د» = min). لا يوجد اختصار من هذا النوع في الكود أو القاموس، فلم تتغير نسخ JavaScript الإنجليزية.
  - **صفحة الهبوط الداكنة:** `.lp-kpi b` و`.lp-kpi small` في `landing-classic.css` صار معهما `overflow-x:clip;overflow-y:visible`، كباقي قواعد القص في 2.4.0. خط Plex Arabic أطول من ارتفاع السطر (1.3) بنحو 2px.
  - **ملاحظة اختبار:** فحص دقة الصور بمتصفح كثافته 1 يخطئ مع `srcset` بالعرض (`w`)، لأن `naturalWidth` يُحسب بالكثافة. الصواب فحص الملف المختار (`currentSrc`) بكثافة الجهاز الحقيقية (2 و3).

- **2.5.0** (ترحيل قاعدة الشبكة 31 إلى 35). طلب المستخدم عشر ميزات بالترتيب، وهذا الإصدار فيه الخمس الأولى:
  - **الفواتير والعقود:** `Services/Bills.php` و`BillController` وجدول `recurring_bills`. الحالة الشهرية في `paid_month`، ويوم 29 فما فوق يصير آخر الشهر. التذكير والتأخير وانتهاء العقد من خطوة في `CronService`.
  - **العمولات والأهداف:** `Services/Commissions.php` و`CommissionController` و`distributors/commissions.php`. العمولة في عمود على فئات الكروت، والهدف والمكافأة على الموزع، والتسوية في `commission_settlements` تظهر في كشف الموزع ولا تدخل في المقبوضات.
  - **الحرارة:** في `PowerMonitor` (`temperatureStep` و`tempLimits`). المستوى يُعتمد بقراءتين متتاليتين، والعودة تحت الحد بـ 3°. الإعدادات `notify.temp` (مطفأ) و`temp.warn` و`temp.crit`، والحدود الخاصة في أعمدة `routers.temp_*`.
  - **الدخول إلى الأجهزة:** `Services/LoginWatch.php` يقرأ `/log` من آخر `.id` محفوظ في `routers.login_log_id` (أول تشغيل يضع نقطة البداية فقط، وإعادة تشغيل الجهاز تُكتشف حين يصغر الرقم). دخول النظام نفسه (اسم مستخدم API وعناوين الخادم) لا يُسجَّل. الإعدادات `login_watch.*` مطفأة افتراضياً.
  - **خطوط الإنترنت:** `Services/InternetLines.php` و`LineController` و`Views/lines/`. الفحص كل 60 ثانية لكل خط: الواجهة وحركتها والـ ping (إلى عنوان الفحص إن طُبّق التحويل، وإلا البوابة). الحالة تتغير بقراءتين متتاليتين. الاستهلاك من فرق عدّادات الواجهة (العدّاد الأصغر يعني إعادة تشغيل). التحويل التلقائي مسارات «تكرارية» على الجهاز: مسار فحص `check_ip/32` عبر البوابة بـ `scope=10`، ومسار افتراضي عبر `check_ip` بمسافة = الأولوية و`check-gateway=ping` و`target-scope=11`، تعليقهما `madix-line:<id>` و`madix-line:<id>:check`. `apply()` يطابق ويحذف القديم، ويُرجع المسارات الافتراضية الأخرى للتنبيه دون لمسها. تغيير ما يمس المسارات يصفّر `applied_at` قبل التطبيق.
  - **عنوان الصفحة من بيانات المستخدم:** `View::$titleIsName` يضع `translate="no"` على العنوان وآخر عنصر في المسار (صفحتا الخط والرابط).
  - **الميزات الباقية بالترتيب:** فلترة المحتوى، وأوامر تيليجرام التنفيذية، والتقرير الشهري التلقائي، وشاشة غرفة التحكم، وحاسبة «لو». ما يغيّر أجهزة MikroTik منها مطفأ افتراضياً.

- **2.6.0** (ترحيل قاعدة الشبكة 36 و37):
  - **الشبكة الآمنة:** `Services/ContentFilter.php` و`FilterController` و`Views/filter/`، والمسار `/filter`، والصلاحية `filter.manage`، وجدول `router_filters` (ترحيل 36)، وإعدادات `filter.*`، وخطوة في `CronService` (تحقق كل `VERIFY_EVERY` = 600 ثانية).
    - نطاق «كل الشبكة»: مدخلات DNS ثابتة في آخر القائمة: نطاقات الاختبار (`CANARIES`) و`regexp` للنطاقات المحجوبة بـ NXDOMAIN، ثم `regexp .*` من نوع `FWD` إلى الخادم العائلي. الفرض الاختياري: `dstnat` للمنفذ 53 من النطاقات الخاصة إلى الجهاز.
    - نطاق «الباقات» (PPPoE): `address-list` على ملفات `sn-pN`، و`dstnat` للمنفذ 53 إلى الخادم العائلي.
    - كل شيء بتعليق `madix-filter:`، والإزالة لا تحذف غيره. `I18n` صار يُبقي `DNS` و`NAT` لاتينيتين داخل المقطع العربي.
  - **أوامر تيليجرام:** `Services/TelegramActions.php` و`TelegramStaff.php` و`CardPdf.php`، وجدولا `telegram_staff` و`telegram_actions` (ترحيل 37)، وإعداد `telegram.actions` (مطفأ).
    - الربط برقم مستخدم تيليجرام ورمز من 8 أرقام من `/account` (10 دقائق، و5 محاولات فاشلة كل 15 دقيقة).
    - الأوامر في محادثة خاصة مسموحة فقط: `/cards` و`/stop` و`/renew` و`/reboot`. زر التأكيد ينفَّذ مرة واحدة، والصلاحيات ونطاق الأجهزة يُعاد فحصها عند الضغط. السجل `telegram.action` مع سجل الخدمة المعتاد.
    - ملف PDF بـ GD وخط Cairo (`app/Support/fonts`، رخصة OFL) عبر `Support/GdText.php` و`ImagePdf.php` و`ArabicShaper.php`. علامة الناقص أو الزائد الملاصقة لرقم تبقى معه.
    - تطبيق أندرويد القديم لا يرسل `telegram__actions`، فيبقى المحفوظ. نموذج الموقع يرسل 0 مخفياً.
    - إصلاح من الجذر: `Gateway::reboot` لم يعد يبتلع فشل الاتصال.
  - **التقرير الشهري PDF:** `Services/MonthlyReport.php`، و`Services/TowerProfit.php` (مشترك مع `ReportController::smart`، والناتج مطابق للقديم). الإعداد `telegram.monthly_pdf` (افتراضياً 1)، والعلامة `telegram.last_monthly_pdf`. يُرسل من `TelegramBot::scheduled` يوم 1 في `monthly_time`. «أرسل الآن»: `POST /telegram/report` مع `type=monthly_pdf` و`month=Y-m`.
  - **غرفة التحكم:** `ControlRoomController` و`Services/ControlRoom.php` و`layouts/wall.php` و`Views/control/` و`css/pages/control.css` و`js/control.js` (مع نسخته الإنجليزية)، ومفتاح `control` في `LiveController` (صلاحية `dashboard.view`). كل جزء بصلاحيته ونطاق أجهزة الموظف. الحركة من الأجهزة المتصلة فقط.
    - `I18n::keep()` يحيط النص بعلامتي العزل U+2068 وU+2069، و`I18n::response` لا يترجم ما بينهما في JSON. تستعمله `ControlRoom` لأسماء الأجهزة والمواقع والخطوط.
    - `DashboardController::money()` استُخرج كما هو (مفتاح التخزين المؤقت لم يتغير).
  - **حاسبة «لو»:** `Services/WhatIf.php` و`WhatIfController` و`Views/whatif/` و`css/pages/whatif.css`، والمسار `/whatif` بصلاحية `profit.view`، GET فقط ولا يكتب شيئاً.
    - الأساس: متوسط الفترة (30 أو 90 أو 180 أو 365 يوماً، أو من أول نشاط إن كان أقصر، وأقلها 7 أيام) محوّلاً إلى شهر. المبالغ المحصّلة من `Finance::collected`، والمصاريف بلا `bill_id` (حتى لا تُحسب الفاتورة مرتين)، والفواتير الدورية السارية اليوم بقيمتها كاملة.
    - السعر لكل فئة: الدخل الفعلي ÷ قيمة القائمة يحفظ نسبة الخصم، وعمولة الموزع تُطرح عن كل كرت. نقطة التعادل = (Σq(u−c) ÷ Σq(u′−c) − 1) × 100.
    - البرج: الدخل الافتراضي متوسط دخل البرج (الاشتراكات والكروت) من `TowerProfit`. الاسترداد = الكلفة ÷ الفرق الشهري، ولا استرداد إن كان الفرق صفراً أو أقل.
    - قيم البطاقات تصغر حسب طولها بـ container queries (`--len`)، والنصوص الطويلة تلتف (`.is-text`).

### نسخة جديدة من المثبّت
إن نزلت نسخة أحدث من `madix-nexus-vps.sh` على فرع آخر: ادمج ذلك الفرع، ثم في `/srv/madix` أنشئ commit أساس جديداً بلا أب من حزمة المثبّت الجديد (فهرس مؤقت + `git commit-tree`)، وانقل التعديلات فوقه بـ `git rebase --onto <الأساس-الجديد> <الأساس-القديم> master`، ثم أعد تصدير الباتش وتحقق منه كما في الأعلى.

### لقطات الردود للاختبارات
- تُحفظ في `android/app/src/test/resources/fixtures/net/`.
- نظّف الأسماء الحقيقية منها قبل الحفظ.

## 4. البناء والفحوص (قبل كل commit)

```bash
cd android
# 1) البناء: لا أخطاء ولا تحذيرات. --rerun يعيد بناء كل الملفات: البناء التزايدي لا يُظهر إلا تحذيرات ما أُعيد بناؤه
./gradlew :app:compileDebugKotlin --rerun :app:compileDebugUnitTestKotlin --rerun --max-workers=2 --no-configuration-cache > /tmp/compile.log 2>&1; echo "EXIT $?"; grep -E "^e:|^w:" /tmp/compile.log
# 2) كل الاختبارات (النتائج في app/build/test-results/testDebugUnitTest)
./gradlew :app:testDebugUnitTest --max-workers=2 --no-configuration-cache -q
# 3) لقطات الشاشة، والصور تخرج في app/build/shots/
./gradlew :app:recordRoborazziDebug --tests "com.madixnexus.android.ui.shots.CableShots" --max-workers=2 --no-configuration-cache -q
# 3ب) جولة على 214 لقطة بالفاتح والداكن من الخادم المحلي (تُتخطى إن لم يعمل). الصور في app/build/shots/tour/<light|dark>/
#     truncated.txt كل نص مقطوع بنقاط، و[كلمة مكسورة] على سطرين، و[حقل] قيمته أطول منه. وorder.txt كلمات رُسمت بغير ترتيبها. لشاشات بعينها: TOUR_ONLY=home,cards
#     المتوقع فيهما: كود hotspot (كتلة أوامر)، ونص login-page المتحرك، وعنوان job الطويل في الشريط العلوي (كامل داخل الصفحة)، ورابط الخادم حين يلتف
#     مع TOUR_ONLY فقط: TallShots (الصفحة كاملة)، WideShots (لوحي)، LandShots (هاتف بالعرض)، OfflineShots، BlackShots (الوضع الأسود). ودونه: LoginShots، BackdropShots
#     TallShots أوفاها: تُظهر ما تحت حافة الشاشة أيضاً، فابدأ بها بعد أي تعديل. وOfflineShots لشاشات الفني وحدها: TOUR_ONLY=field,field-task
#     تنبيه: الصور لا تُكتب إلا بمهمة recordRoborazziDebug؛ testDebugUnitTest يشغّل الجولة دون حفظ صور (اختصرها بـ TOUR_ONLY=home)
#     -Pforks=3 يوزّع الأصناف على ثلاث عمليات. لا تشغّل بناءين معاً
./gradlew :app:recordRoborazziDebug --tests "com.madixnexus.android.ui.shots.TourShots" -Pforks=2 --max-workers=2 --no-configuration-cache -q
#     الجولة نفسها على ثلاثة أجزاء معاً، في نحو ثلث الوقت:
TOUR_PARTS=1 ./gradlew :app:recordRoborazziDebug --tests "com.madixnexus.android.ui.shots.TourPart*" -Pforks=3 --max-workers=4 --no-configuration-cache -q
#     النوافذ كلها (126) على أضيق هاتف (WindowLandShots مثلها بالعرض): تُضغط أزرارها وتُصوَّر في app/build/shots/windows/، وما لم يُفتح منها في missing-*.txt
#     قبلها مباشرة: php dev/seed-tour.php /srv/madix، فالاستهلاك الحي يُحسب ربع ساعة فقط، ودونه لا تُفتح نافذتا السرعة
TOUR_PARTS=1 TOUR_ONLY=windows ./gradlew :app:recordRoborazziDebug --tests "com.madixnexus.android.ui.shots.WindowPart*" -Pforks=3 --max-workers=4 --no-configuration-cache -q
#     TOUR_SDK=30 مع أي جولة: كما يُرسم على هاتف أقدم بلا تمويه
#     وضوح كل نص من بكسلات الصور (TOUR_TEXTS=1 مع الجولة، ثم):
python3 ../dev/contrast.py app/build/shots/tour/light
# 3ج) Lint: يجب ألا يكون في app/build/reports/lint-results-debug.xml أي <issue>
./gradlew :app:lintDebug --max-workers=2 --no-configuration-cache -q
cd ..
# 4) الاستيرادات: ترتيب نمط Android Studio، ثم كشف غير المستخدم (يجب ألا يطبع شيئاً)
python3 dev/sort_imports.py <ملفات.kt>
python3 dev/unused_imports.py <ملفات.kt>
# 5) لا محارف اتجاه خفية في الشيفرة
python3 -c "import re,glob;b=re.compile('[\\u200b-\\u200f\\u202a-\\u202e\\u2066-\\u2069\\ufeff]');print([f for f in glob.glob('android/app/src/**/*.kt',recursive=True) if b.search(open(f,encoding='utf-8').read())])"
```

### اختبارات اللقطات
- مثال جاهز: `ui/shots/CableShots.kt`.
- الإعداد: `@Config(sdk = [35], qualifiers = "w400dp-h2600dp-xxhdpi", application = android.app.Application::class)`. الـ application العادي يتجاوز `MadixApp` الذي يحتاج AndroidKeyStore.
- انظر إلى الصور فعلاً قبل أن تحكم على التصميم.
- **دخول اختبارات التكامل:** عبر `LocalServer.signIn(app)` في `app/src/test/java/com/madixnexus/android/LocalServer.kt`، ومعه `LocalServer.up()`.
  - السبب: الخادم يقبل 30 محاولة دخول كل 10 دقائق من العنوان نفسه.
  - الجلسة واحدة لكل الاختبارات، محفوظة في `app/build/local-server-session.json`، ولا تُطلب جديدة إلا إن رفضها الخادم.
  - لا تستدعِ `auth.login` في اختبار جديد.
- اختبارات التكامل تعمل مقابل الخادم المحلي (تُتخطى إن لم يعمل)، وكل اختبار يحذف ما ينشئه من دفعات وقوالب. ما يبقى في قاعدة التجربة مقصود:
  - `data/CardAdminFlowTest.kt` يضيف عملية مزامنة سرعة في كل تشغيل، ويحذف دفعة الاستيراد التي يضيفها وبقايا التشغيلات القديمة («اختبار استيراد N»).
  - `data/BatchFlowTest.kt` يترك عملية بيع ملغاة في كل تشغيل، لأن المبيعات لا تُحذف في الموقع، بل تُلغى فقط.
  - الواجهة يجب أن تعرض الأسماء الطويلة دون قص.

### مطبّات معروفة
- **أداة الكتابة تحوّل `\uXXXX` إلى محارف حقيقية:** لعزل الاتجاه استعمل `Fmt.ltr(...)`، ولا تكتب المحارف بنفسك.
- **دوال @Composable داخل `LazyListScope`:** لا تُستدعى مباشرة، ضعها داخل `item {}`.
- **`Runner.run` و `fetch`:** يرجعان فوراً إذا كان هناك عمل جارٍ. للتحديث المتكرر استعمل عدّاداً مع `LaunchedEffect`.
- **مفاتيح LazyColumn:** يجب أن تكون فريدة؛ استعمل `distinctBy`.
- **القياس الذاتي:** لا تضع `BoxWithConstraints` ولا `LazyRow` داخل صف يُقاس بـ `IntrinsicSize`، فهذا يسبب انهياراً.
- **ردود الخادم:** دائماً `ok` + بيانات، والنماذج بقيم افتراضية حتى لا يكسرها حقل ناقص.
- **كشف النص المقصوص في الجولة:** بالنقاط فقط (`isLineEllipsized`). جرّبتُ `hasVisualOverflow` و `multiParagraph.didExceedMaxLines` تحت Robolectric، فعلّما على كل النصوص تقريباً. النص المقصوص بلا نقاط يُكشف بالنظر إلى الصور، مثل شرائح بطاقة جهاز MikroTik، وقد صارت `FlowRow`.
- **«محاولات كثيرة» من الخادم المحلي:** نافذة الدخول ثابتة لعشر دقائق، في جدول `throttle` في `mnx_platform`. وقت النافذة بتوقيت Asia/Gaza، وMariaDB بتوقيت UTC. انتظر حتى تنتهي.
- **`PdfDocument` تحت Robolectric:** يفشل بـ «document is closed!». الاختبارات تتحقق من دعمه أولاً وتتخطى كتابة PDF إن لم يكن مدعوماً، والرسم نفسه يُختبر على `Bitmap`.
- **التحذيرات لا تظهر في البناء التزايدي:** Gradle يعيد بناء الملفات المتغيرة فقط، فلا تظهر تحذيرات الملفات الأخرى. افحص دائماً بـ `--rerun` كما في الأمر (1). هكذا ظهرت 40 تحذيراً قديماً، وأُصلحت كلها.
- **نتيجة `runCatching` المهملة:** Kotlin 2.5 ينبّه عليها. إن كان الإهمال مقصوداً فاكتب `val _ = runCatching { … }`.
- **حقول النص بالقيمة (`BasicTextField(value, onValueChange)`):** Compose 2026.12 أوقفها لصالح `TextFieldState`. التطبيق يفلتر الإدخال في `onValueChange`، مثل الأرقام فقط وحد الطول، والنقل إلى الواجهة الجديدة يحتاج `InputTransformation` لكل حقل، فهو مهمة مستقلة.
  - حتى ذلك الحين، كل استدعاء معلَّم بـ `@Suppress("DEPRECATION")` ومعه تعليق، في 8 مواضع.
  - المواضع: `Field` و `SearchBox` في `Controls.kt`، و `Inputs.kt` (اثنان)، و `Composer.kt`، و `Search.kt`، و `Card.kt`، و `Sms.kt` مع `SmsTokenHighlight`.
- **اختبارات Compose:** تستعمل `androidx.compose.ui.test.junit4.v2.createComposeRule`، لأن الأولى موقوفة.
- **نتائج الاختبارات من الذاكرة المؤقتة:** `testDebugUnitTest` بلا `--rerun` قد يُستعاد `FROM-CACHE`، فتظهر نتائج قديمة بتخطي اختبارات التكامل. شغّله دائماً بـ `--rerun` والخادم المحلي يعمل.
- **اختبارات التكامل على عملية واحدة:** لا تشغّل `testDebugUnitTest` كاملاً بـ `-Pforks=2` أو أكثر والخادم المحلي يعمل: `BatchFlowTest` يولّد كروتاً بطول 9 فيحفظه الخادم افتراضياً، ويفشل `CardAdminFlowTest.moduleSettingsSavedAsIs` إن عمل معه في اللحظة نفسها.
- **بعد `dev/local-server.sh setup` جديد:** شغّل `dev/seed-fleet.php` ثم `dev/seed-map.php` ثم `dev/seed-tour.php` قبل الاختبارات (الأول يفعّل ميزة الفني، والأخير يضبط البوت وDrive الوهميين ويملأ قراءات آخر يوم، فأعده إن مرّت ساعات)، واضغط `dev/own-page` في ملف ZIP وارفعه إلى `hotspot/page/custom` (لصور `page-file*`). من دونها تفشل `OfflineShots` و`SettingsFlowTest.outageAlertLimitsAndEscalation` وتُتخطى اختبارات الفني وDrive.
- **`ModalNavigationDrawer` يطلب التركيز حين يُفتح:** يذهب لأول عنصر يقبله داخله، وهو حقل البحث، فتظهر لوحة المفاتيح. لذلك إطار `SideMenu` عليه `focusTarget()`.
- **`ModalDrawerSheet(drawerState, …)`** يضيف تصغيراً مع سحب الرجوع. التطبيق يستعمل النسخة بلا `drawerState` ومعها `BackHandler` خاص.
- **إعادة تسمية مجلد موارد:** قد يفشل الدمج التزايدي بعدها بـ `mipmap/ic_launcher not found`. أعد الدمج كاملاً: `./gradlew :app:mergeDebugResources --rerun :app:packageDebugResources --rerun :app:processDebugResources`.
- **الضغط في اختبار الخريطة:** الضغطة الواحدة لا تُعتمد إلا بعد مهلة الضغط المزدوج، فقدّم الساعة بعدها (`compose.mainClock.advanceTimeBy(600)`) كما في `ui/MapScreenTest`.
- **`$$serializer` في أوامر الطرفية:** داخل علامتي تنصيص مزدوجتين يقرؤها bash متغيراً فيضيع البحث في `mapping.txt`. استعمل التنصيص المفرد: `grep -c '\$\$serializer ->' mapping.txt`.
- **ترتيب الكلمات والأرقام:** `AndroidBidi` يخطئ في العزل المتداخل، فلا تضع `Fmt.ltr` داخل عزل آخر. و`\w` في تعابير ICU يشمل العربية، فاكتب المجال صريحاً. و`String.format` دائماً مع `Locale.US`.
- **قص الهمزات:** `.clip(RoundedCornerShape(...))` على نص بلا حشوة يقص أعلى الحروف. ضع الحشوة قبل القص.
- **`FlowRow` داخل `IntrinsicSize.Min`:** تضيع أسطره. للخط الجانبي الملوّن استعمل `Modifier.sideLine`. وصف فيه أكثر من `Tag` يكون `Chips{}`.
- **التدوير:** النشاط لا يُعاد إنشاؤه، فلا تقرأ مقاس الشاشة أو الثيم من `resources` عند الإنشاء. يحرسه `RotationTest`.
- **مُعدِّلات خاصة:** اكتبها `fun Modifier.x(...)` وبلا `@Composable`، وإلا اعترض Lint. ما تحتاجه من `Local…` مرّره من حالة تُنشأ بـ `remember` كما في `ChipTrack.kt`.
- **WebView تحت Robolectric:** لا يرسم المحتوى. قواعد «تحديد بالنقر» تُختبر في `ui/hotspot/PageViewTest` وفي متصفح حقيقي على `res/raw/page_pick.js`.
- **Maven Central يرد 429:** إن رفض تنزيل `org.robolectric:nativeruntime-dist-compat` (حد الطلبات)، يمكن، بموافقة المستخدم، إضافة سكربت init في `~/.gradle/init.d/` خارج المستودع يجلب هذا الملف وحده من مرآة Google الرسمية `https://maven-central.storage-download.googleapis.com/maven2/` عبر `exclusiveContent`. لا يُرفع هذا السكربت. في جلسة 3.1.0 رُفضت كل المكتبات بـ 429، فاستُعملت المرآة لها كلها على تلك الحاوية وحدها.

## 5. المهام المتبقية (بالترتيب)

### المهمة 1: الوضع الفاتح (اكتملت)
- الفاتح افتراضي، خلفية `Blueprint`، ظل ناعم للبطاقات، الدخول والقفل يتبعان الثيم، شاشة الإقلاع تطابق الثيم، والجولة على 44 شاشة نظيفة بالوضعين.

### المهمة 2: إدارة الكروت (اكتملت)
- الخادم: `MobileCardsController` (الفئات كاملة بأعدادها ونموذجها، الحسابات الخاصة، الاستيراد مع المعاينة، مختصر الأرقام، إعدادات الأقسام الثلاثة) والأوامر تمر بمتحكمات الموقع نفسها. مفاتيح الميزات: `cards_admin` و `module_settings`.
- التطبيق: الفئات تذاكر ملوّنة بمخزونها وطيف المخزون، نموذج فئة بمعاينة حية وترتيب، الحسابات الخاصة (قائمة بعدادات الوقت والبيانات وتفعيل/إيقاف مباشر، ونموذج كامل)، استيراد من ملف Excel/CSV/TXT أو لصق مع جدول معاينة وتحديد الأعمدة، مختصر الأرقام (نسبة التغطية، بحث، تخصيص وإزالة)، وإعدادات الكروت والمشتركين.
- `ModuleSettingsR("hotspot")` جاهزة لصفحة Hot Spot في المهمة 3.

### المهمة 3: صفحات Hot Spot والإعدادات (#17) — اكتملت
**الخادم:** في الباتش، commits «Hot Spot hub, login log, ads and login page; Telegram bot; outage, system settings and backups; server status»، و«download single files and login.html of the custom Hot Spot page»، و«MikroTik count per area and the area id of each router».

**التطبيق:**
- **Hot Spot:**
  - `HotspotScreen` للربط، و `LoginLogScreen` لسجل الدخول.
  - `HotspotAdsScreen` و `AdFormScreen` للإعلانات.
  - `ModuleSettingsR("hotspot")` للإعدادات.
- **صفحة الدخول** `hotspot/LoginPage.kt` (`LoginPageScreen(tab)`):
  - **الصفحة الجاهزة** (`ReadyPageModel`):
    - التصميم.
    - اللون: لون التصميم، أو 8 ألوان، أو لون مخصص بلوحة وحقل HEX.
    - الخط، وبيانات الشبكة، والصور.
    - زر الدفع، والبطاقات، والإعلانات.
    - معاينة أصلية `PagePreview` ومقياسا الحجم.
  - **صفحتي** (`CustomPageModel`):
    - الرفع: ملفات، أو مجلد كامل عبر `Picked.tree`. الدفعات مثل الموقع (`pageBatches`)، ويُحدَّد جذر المجلد بـ `pageRoot`.
    - القراءة من MikroTik.
    - شرائح الفحص.
    - الملفات: تنزيل وحذف، والحزمة الأصلية والمربوطة.
    - المحدِّدات مع «مكان الإعلانات».
  - **الأجهزة:** حالة آخر نشر، والنشر والاسترجاع عبر `RoutersSheet` ثم `JobR`.
- **الإدارة:**
  - تيليجرام وروابطه.
  - إعدادات النظام بأقسامها، والنسخ الاحتياطي.
  - حالة الخادم: للمالك، على الخادم غير المنصة.
  - إعدادات الانقطاعات، من زر في شاشة الانقطاعات.
- **التوصيل:**
  - كل المسارات في `App.kt`.
  - في `More.kt`: مجموعة «Hot Spot» ومداخل الإدارة، كلها حسب الصلاحية والميزة.
  - روابط `routeFor`: hotspot/*، telegram، settings?tab=، server، outages/settings، subscribers/settings، routers?area=، subscribers?area=.
- **المناطق:**
  - عدد أجهزة MikroTik في كل منطقة كالموقع، وشريحته تفتح `RoutersR(area)`.
  - البطاقة تفتح المشتركين لمن يملك `subscribers.view`، وإلا التعديل.
- **التنزيل:** `Api.download()` يقبل صفحة HTML مرفقة للتنزيل، مثل login.html.
- **الاختبارات:**
  - `ui/hotspot/LoginPageTest`: الدفعات، وجذر المجلد، والألوان، وحقول الحفظ.
  - `data/LoginPageFlowTest`: تكامل مع الخادم المحلي.
  - إدخالات `RoutesTest`.
  - 65 شاشة في الجولة.
  - لقطة الخادم من ردّ تجريبي (`serverStatus` في `TourShots.kt` عبر `MockWebServer`)، لأن النسخة المحلية منصة فيرد `/server` بـ 404.

### المهمة 4: ميزات المنصة (#13) — اكتملت
**الخادم:** commit «Mobile API: platform features…» في الباتش، ومتحكمه `MobilePlatformController`. كله داخل `if (\App\Core\Platform::enabled())`.
- `platform/status`: المرحلة، والشريط (readonly أو grace أو trial أو expiring)، والإعلانات، وشارتا `inbox_waiting` و `support_unread`.
- `inbox` و `inbox/{id}` و `inbox/{id}/poll`. الأوامر reply وmode وclose تمر بـ `InboxController`.
- `support` و `support/{id}`، والأوامر بـ `SupportController`.
- `billing` و `billing/invoice/{id}`. طلب التحويل (multipart) والبريد والإيصال بـ `BillingController`.
- وضع القراءة فقط يسمح بأوامر الاشتراك والدعم فقط (`Tenant.php`).
- الحساب المتوقف يرد 403 فيه `blocked` والعنوان والسبب ورابط واتساب (`Kernel.php`).
- `dev/seed.php` يزرع بيانات المنصة: باقات، حسابات بنكية، دفعات بفواتير، طلبات تحويل بإيصالات، تذاكر، إعلان، ومحادثات. الثانية من دردشة الموقع كي يعمل الرد محلياً بلا واتساب.

**التطبيق** (`ui/screens/platform/`):
- `PlatformBanners`: شريط الاشتراك والإعلانات في الرئيسية والمزيد، كرأس صفحات الموقع.
- `InboxScreen` و `ChatScreen`:
  - فلاتر وشارات، وتحديث القائمة كل 20 ث والمحادثة كل 4 ث.
  - الاستلام والإعادة للمساعد والإغلاق.
  - تحذير واتساب بعد 24 ساعة، والمشترك المعروف من رقمه.
- `SupportScreen` و `TicketScreen`.
- `BillingScreen`:
  - الحالة بحلقة الأيام، وواتساب المنصة، والباقات.
  - الطلبات وإيصالاتها (صورة أو PDF)، والفواتير، والبريد.
- `TransferScreen`: المبلغ يتبع الباقة والمدد ما لم يعدّله المستخدم، والإيصال صورة أو PDF حتى 6 ميغابايت.
- `InvoiceScreen`: فاتورة PDF أصلية (`drawInvoice`) بتصميم فاتورة الموقع، مع معاينة ومشاركة وطباعة.
- `BlockedScreen`: تغطي التطبيق عند توقف الحساب، مع السبب وواتساب وإعادة المحاولة والخروج.
- **التوصيل:**
  - «رسائل المشتركين» في مجموعة المشتركين، ومجموعة «المنصة» (الاشتراك والدعم)، بشارات كالموقع.
  - روابط `routeFor`: inbox، support، billing/invoice.
- **الاختبارات:**
  - `data/PlatformFlowTest`: تكامل لا يغيّر البيانات.
  - `core/ApiBlockedTest`: رد التوقف بخادم وهمي.
  - إدخالات `RoutesTest`، مع صياغة المدد `monthsLabel`.
  - 9 شاشات جديدة في الجولة.

### المهمة 5: الطباعة والتصدير (#14) — اكتملت
**الخادم:** commit «Mobile API: card printing from the app…» ثم «cards to print are only the existing ones…» في الباتش.
- `MobilePrintController`: `print` (القوالب بتصاميمها، الدفعات، الباقات، الحقول ومثالها، روابط الصور كاملة)، و `print/cards` حسب المصدر. يعيد الكروت الموجودة فقط، بلا تكرار وبترتيب أرقامها، فتطابق الأرقام بيانات الكروت واحداً بواحد.
- الأوامر عبر `PrintController` في الموقع: `print/mark`، و `print/templates` للحفظ، والنسخ، والحذف مع التراجع، و `print/upload`.
- التصدير جاهز في الخادم: `cards/export`، `subscribers/export`، `sales/{id}/export`، `reports/export`.

**التطبيق:**
- `screens/cards/Print.kt` فيه `PrintScreen`:
  - المصادر: دفعة، باقة بعدد، نطاق تسلسلي، كروت محددة (`ids`)، وعملية بيع (`sale`).
  - القوالب: جديد، تعديل، نسخ، وحذف مع تراجع.
  - معاينة الصفحات، والطباعة عبر خدمة الطباعة بمقاس ورق القالب، وتعليم الكروت كمطبوعة.
- `screens/cards/Designer.kt` فيه `TemplateScreen`:
  - سحب العناصر، ومقبضا العرض والارتفاع.
  - خطوط المحاذاة التلقائية (SNAP 1.2) والشبكة كما في الموقع.
  - خصائص العنصر والكرت والورق، ورفع الصور.
- **مطابقة الموقع:** تحققتُ بالبكسل مقابل صفحة الطباعة HTML وتصدير PDF في الموقع.
  - الشبكة من أعلى اليمين، والتقريب لجزء من مئة.
  - التصغير: إن زاد عرض النص (+1.6 ملم مع الخلفية) عن الصندوق بأكثر من 1px، يصير الحجم max(3, الحجم × النسبة × 0.97).
  - اتجاه النص من أول حرف قوي، كما في `unicode-bidi: plaintext`.
  - الإطار فوق العناصر، وخطوط القص 1.2/0.8 ملم على بعد 0.6.
  - الخلفية cover، ورمز QR مطابق، وروابط الخط.
- **الروابط:**
  - `/print?source=…` و `/print/render?…` تفتح `PrintR`.
  - `/print/templates/{id|create}` تفتح `TemplateR`.
- **الاختبارات:**
  - `core/CardSheetTest`.
  - `core/QrCodeTest`: بصمات من مكتبة الموقع نفسها. قارنتُ أيضاً 1643 نصاً، فكانت كلها متطابقة.
  - `data/PrintFlowTest`: تكامل يغطي المصادر، وحفظ القالب ونسخه وحذفه، ورسم صفحة لكل قالب في `app/build/shots/print/`.
  - حالات `RoutesTest`.
- `dev/local-server.sh` صار يخدم الملفات الثابتة عبر `router.php`، فتظهر الصور المرفوعة.

**نقاط الدخول والتصدير (5c):**
- **الطباعة من كل مكان يطبع منه الموقع:**
  - صفحة الدفعة `BatchR`: الأرقام، وأول الكروت، والاسم والملاحظات، وربط أجهزة MikroTik، والحذف. الكروت المستخدمة أو المباعة تحتاج تأكيداً قسرياً.
  - الكروت المحددة `PrintR(ids=…)`، أو كل نتائج البحث `PrintR(filter=…)` بفلاتر القائمة (`CardFilters`).
  - تفاصيل الكرت، وعملية البيع، والباقات.
  - بطاقة «طباعة الكروت» في «المزيد» لمن عنده `cards.print` أو `print.templates`.
- **بيع المحدد:** `sales/selection` يجمع الكروت المتاحة حسب الباقة، و `NewSaleR(ids=…|filter=…)` يبيعها.
- **التصدير** عبر `rememberExporter()` و `ExportSheet` (Excel أو CSV):
  - `cards/export` بفلاتر القائمة، و `cards/bulk` للمحدد أو لكل النتائج.
  - `subscribers/export`، و `sales/{id}/export`.
  - `reports/export` لكل جدول، وينتهي بسطر الإجمالي كما يظهر تحت الجدول.
- **طباعة التقارير** (`screens/ops/ReportPdf.kt`): PDF أصلي بتنسيق طباعة الموقع.
  - رأس فيه الشعار واسم الشبكة والعنوان والفترة. في الصفحات التالية رأس مختصر، وفي كل صفحة تذييل «صفحة X من N».
  - بطاقات الأرقام، والرسم بالأعمدة والخطوط. `ChartScale` مشترك مع الشاشة، ومحوره يتسع للقيم السالبة.
  - الجداول تتوزع على الصفحات ورأسها يتكرر، ويصغر الخط حتى 5.6 لتتسع الأعمدة. الأرقام والمبالغ بلا التفاف وباتجاه LTR، كما في الموقع.
  - `reportBitmaps` يرسم الصفحات نفسها صوراً للاختبارات.
- **الاختبارات:**
  - `data/BatchFlowTest`: صفحة الدفعة، والطباعة بالفلاتر، والتصدير، وبيع المحدد وإلغاؤه، والحذف، على دفعة يولّدها ثم يحذفها.
  - `ui/ReportPdfTest`: تقرير طويل وعريض، وكل أنواع التقارير من الخادم مع تصديرها. الصور في `app/build/shots/report/`.
  - `PrintFlowTest.manyIdsAreRequestedInChunks`: على دفعة مؤقتة من 320 كرتاً.
  - حالات `RoutesTest`.
- **الجولة:** `batch`، `print`، `print-filter`، `designer`، `sale`.

### المهمة 6: الفحوص النهائية (#6) — اكتملت
- **Lint:** `lintDebug` بلا أي ملاحظة (الأمر 3ج في القسم 4). ما أُصلح:
  - `Box` بدل `BoxWithConstraints` غير المستخدم في `QuickActions` (`Dock.kt`).
  - `offset { IntOffset(...) }` بدل `offset(x)` في المقطع والمفتاح (`Controls.kt`)، فتُقرأ الحركة عند التموضع دون إعادة تركيب في كل إطار.
  - `mutableIntStateOf` و `mutableLongStateOf` للأرقام: الاشتراك، وحقل الخطوة، والبحث، والاستهلاك.
  - دوال androidx.core: `scale` و `createBitmap` في `Picked.kt`، و `edit {}` في `PlatformState.kt`، و `withScale` في `Designer.kt`.
  - `mipmap-anydpi-v26` صار `mipmap-anydpi`، لأن أقل إصدار 26.
  - `tools:targetApi="33"` في البيان لسمتي `localeConfig` و `enableOnBackInvokedCallback`.
  - الحزمة لا تُقسَّم حسب اللغة، لأن الواجهة عربية دائماً.
- **ما بقي مقصوداً، وسببه مكتوب في ملفه:**
  - الاتصال بلا HTTPS مسموح (`network_security_config.xml`)، لأن الخوادم الذاتية بلا نطاق تعمل بعنوان IP. اتصالات HTTPS تبقى متحقَّقاً منها بشهادات النظام.
  - `VectorRaster` في `splash_mark.xml`: 240dp هو مقاس أيقونة الإقلاع في أندرويد 12.
  - `OldTargetApi` معطّل: targetSdk يبقى 36 حتى يُجرَّب التطبيق على أندرويد 17 (API 37).
- **الجولة:** 80 شاشة بالفاتح والداكن، رُوجعت كلها بالنظر، و `truncated.txt` فارغ. آخر إصلاح فيها: تشخيص الكابل في فحص الكابلات يظهر كاملاً بلا قص.
- **الاختبارات:** 78/78 ناجحة دون تخطٍّ، والبناء الكامل بلا تحذيرات.

### المهمة 7: الإصدار (#7) — اكتملت
- **مفتاح التوقيع:**
  - RSA 4096، والاسم المستعار `madix-nexus`، وصالح حتى 2056. بصمة الشهادة SHA-256: `a32190942ffc4d507b97180fff3995dbd385bac0c3efe06405288af6cdb043ac`.
  - أُنشئ خارج المستودع وسُلِّم للمستخدم مع كلمة مروره. لا يوجد في المستودع ولا في أي جلسة لاحقة.
  - كل تحديث للتطبيق يجب أن يُوقَّع به، فاطلبه من المستخدم: ملف المفتاح، ثم كلمة المرور عبر متغيرات البيئة (`MADIX_KEYSTORE`، `MADIX_KEYSTORE_PASSWORD`، `MADIX_KEY_ALIAS`، `MADIX_KEY_PASSWORD`) أو `android/signing.properties` الذي لا يُرفع.
  - **تنبيه:** إن غاب المفتاح يوقّع `assembleRelease` بمفتاح debug دون خطأ. لا توزّع نسخة كهذه أبداً. تحقق دائماً بـ `apksigner verify --print-certs` أن البصمة هي أعلاه.
- **التطبيق 3.0.0** (رقم البناء 300):
  - مبني بـ `./gradlew :app:assembleRelease --no-configuration-cache` (معه `lintVitalRelease`) ومصغّر بـ R8.
  - الملف `Madix-Nexus-3.0.0.apk`، بحجم 5,309,183 بايت، وبصمته SHA-256: `8a4986eaca21d3cd89f41fd785699ab4041ea34e03e02f2c3f8c62b3c4fa66bd`.
  - في المستودع: `release/Madix-Nexus-3.0.0.apk` (حلّ محله 3.0.1)، ورابط تحميله المباشر من الفرع في README. إنشاء إصدار GitHub (Releases) مرفوض لهذا النوع من الجلسات (403)، فوُضع الملف في الفرع.
- **فحص نسخة R8** (لا محاكي أندرويد هنا، فلا KVM):
  - كل الأصناف الـ 446 المعلَّمة `@Serializable` بقي لها `$$serializer` في `mapping.txt`.
  - لا انعكاس (reflection) على أصناف التطبيق، ومسارات التنقل وسائطها Long وInt وString فقط.
  - ملفات `META-INF/services` أعاد R8 كتابتها متسقة (Coil والـ coroutines).
  - كل ملفات `res/` الخاصة بالتطبيق بقيت بعد تقليص الموارد.
  - `SERVER_URL` و`SIGNUP_URL` الصحيحان في الـ dex، ولا عنوان محلي فيه.
- **المثبّت 2026.12.07-7abe4431:**
  - حزمته من `/srv/madix` عند `7abe443`، ومبنية بـ `dev/build_payload.py` (الأمر في القسم 3).
  - تحقّق: حزمة 2026.12.05 مع الباتش (27 إيداعاً) تساوي الحزمة الجديدة ملفاً بملف، و`php -l` على 417 ملفاً بلا أخطاء.
  - تثبيت جديد منه على 8091: 118 مساراً GET للتطبيق، منها 100 بنجاح، والباقي ردود متوقعة، ولا خطأ 500.
  - `dev/local-server.sh` لا يطبّق الباتش إن كانت الحزمة تحويه، ويقبل `MADIX_INSTALLER` لحزمة أخرى.
- **README** عربي جديد: تحميل التطبيق وتثبيته، وتحديث الخادم والرجوع عنه (الرابط المثبّت `a511bbe…`)، والاختبارات، وما لم يُختبر.
- **لم يُجرَ:** تشغيل التطبيق على هاتف أو محاكٍ، والتحديث على خادم Ubuntu حقيقي، وأجهزة MikroTik حقيقية.

### الإصدار 3.0.1 (ملاحظات المستخدم بعد 3.0.0) — اكتمل
- الخادم `https://madix.org`، والإصدار 3.0.1 (رقم البناء 301) في `app/build.gradle.kts`.
  - **نقل الجلسة:** من يحدّث من 3.0.0 جلسته محفوظة على الخادم القديم المدمج، فتبقى عليه. `SessionStore.moveOldServer()` ينقلها مع سجل البصمة إلى `BuildConfig.SERVER_URL` بلا دخول جديد، ولا يمس خادماً اختاره المستخدم من اللوح المخفي.
- **القائمة الجانبية** (`ui/shell/Menu.kt`) هي الافتراضية، وتُبدَّل من الإعدادات ← «القائمة» بين «قائمة جانبية» و«عناصر» (صفحة المزيد)، وتُطبَّق فوراً (`MenuStyle` في `SessionStore`).
  - مجموعات تنطوي وتُحفظ (`menuClosed`)، وبحث بتوحيد الحروف كالموقع (`menuNorm`)، والتاريخ والإصدار أسفلها.
  - زر «☰» عائم أعلى الشاشات بلا زر رجوع (`LocalMenu` و`MenuButton` في `Scaffold.kt`، وفي رأس الرئيسية)، وتبويب «المزيد» في الشريط يصير «القائمة».
  - إطار القائمة يأخذ التركيز حين تُفتح (`focusTarget`)، لا حقل البحث، فلا تظهر لوحة المفاتيح وحدها. بعد إغلاقها يُمسح البحث ويُترك حقله.
- **الإجراءات السريعة** (زر + في الشريط): كانت لا تظهر لأن عناصرها قيست داخل صندوق 1dp. صارت `Layout` يقيسها بلا قيود، في قوس حول النواة. «MikroTik» بدل «مهمة».
- **التنقل بين الصفحات** (`ui/App.kt`): انزلاق كامل 420ms بلا تصغير، والصفحة الخلفية تتحرك ربع العرض. سحب الرجوع يتبع الإصبع من الحافة بلا تصغير (`predictivePopEnterTransition`).
- التذييل سطر واحد تحت الشريط، والشريط أنزل.
- **الخريطة ببلاطات حقيقية كالموقع** (كانت رسماً على خلفية فارغة). التصميم في «أنماط مهمة» و `core/map/Tiles.kt`:
  - الشارع (OpenStreetMap) افتراضياً، وزر الطبقات يبدّل إلى القمر الصناعي (Esri مع طبقة الحدود والأسماء)، والاختيار يُحفظ. في الداكن تُقلب ألوان الشارع بمرشح الموقع نفسه. نص الحقوق أسفل الخريطة، و«OpenStreetMap» فيه يفتح صفحة حقوقها في المتصفح.
  - كالموقع: الروابط بألوانها (اللاسلكي متقطع متحرك)، وحالة الموقع من أجهزته، والتكبير من 3 إلى 19، و«كل الشبكة» يعرض كل العلامات بهامش، وفتح الخريطة على جهاز أو موقع يكبّر عليه.
  - زيادة على الموقع: إظهار المشتركين وإخفاؤهم، وأسماء العلامات على الخريطة (تُخفى بزر ويُحفظ)، وبطاقة الموقع فيها أجهزته، وبطاقة الجهاز فيها موقعه.
  - **طبقات Google:** الموقع يستعملها إن كان في الإعدادات مفتاح خرائط Google (`map.google_key` للشبكة أو `maps.google_key` للمنصة)، عبر `tile.googleapis.com` بجلسة. التطبيق لا يستلم هذا المفتاح، ومفاتيح المتصفح عادةً مقيدة بعنوان الموقع، فبقي التطبيق على OpenStreetMap وEsri. إضافتها تحتاج مفتاحاً يسمح بالتطبيق ومساراً في الخادم يعطيه له.
  - **سياسة OpenStreetMap:** بلاطاتها مجانية للاستعمال المعتدل، بشرط التعريف بالتطبيق والحفظ على القرص وإظهار الحقوق، وكلها مطبّقة. إن كثر المستخدمون كثيراً فالأنسب خادم بلاطات خاص أو مزوّد تجاري، والتبديل في `MapBase.layers()` وحدها.
- **اختبارات جديدة:** `core/map/TilesTest` (الإسقاط مقابل صيغة OSM)، و `core/map/TileStoreTest` (التعريف بلا رمز دخول، والحفظ أسبوعاً، وطلب واحد لكل بلاطة، والإلغاء)، و `data/MapFlowTest`، و `ui/MapScreenTest` (بطاقتا الموقع والجهاز والضغط على الخريطة)، و `core/store/SessionStoreTest` (نقل الجلسة). المجموع 89/89 دون تخطٍّ، والبناء الكامل بلا تحذيرات، وLint بلا ملاحظات.
- **الجولة:** 86 شاشة بالفاتح والداكن، منها الخريطة كاملة وعلى موقع وعلى جهاز، رُوجعت بالنظر، و `truncated.txt` فارغ.
- **التطبيق 3.0.1** (رقم البناء 301): موقّع بالمفتاح نفسه (البصمة في المهمة 7)، فيُثبَّت فوق 3.0.0.
  - الملف `release/Madix-Nexus-3.0.1.apk` (حلّ محل 3.0.0)، بحجم 5,367,631 بايت، وبصمته SHA-256: `4503e89c4152ec21ad61cbe19d66b95aa7b8ec95591028d7130965a93e111d6b`.
  - فحص R8 كما في المهمة 7: كل الأصناف الـ 447 المعلَّمة `@Serializable` بقي لها `$$serializer`، و `https://madix.org` في الـ dex بلا عنوان محلي.
- **لم يُجرَ:** تشغيله على هاتف حقيقي، وجلب البلاطات من خوادمها الحقيقية (شبكة هذه البيئة لا تصلها، فجُرّبت ببلاطات مولّدة).

### المهمة 8: أندرويد 3.1.0 والخادم 2.9.0 — اكتملت، والملف موقّع
طلب المستخدم: «بدي تعمل كل الناقص في تطبيق الأندرويد»، ثم «زبط الأيقونات بشكل حديث وعالمي وأنيق».

- **صفحات الويندوز وخادم 2.8.0:** الخطوط (`Lines.kt`)، والجودة (`Links.kt`)، وRADIUS (`Radius.kt`)، والشبكة الآمنة (`Filter.kt`)، والدخول إلى الأجهزة (`DeviceLogins.kt`)، ومسارات الشبكة (`Metro.kt`، `MetroTowers.kt`)، وغرفة التحكم (`Control.kt`)، ومركز المتابعة (`Operations.kt`)، والفواتير (`Bills.kt`)، والعمولات (`Commissions.kt`)، وحاسبة «لو» (`WhatIf.kt`)، ونوافذ بطاقات اللوحة (`DashPops.kt`).
- **ما كان في الموقع وحده (يحتاج الخادم 2.9.0):**
  - النسخ على Google Drive (`Drive.kt`)، والتنبيه الفوري والتصعيد وحدود الحرارة، ودولة الرسائل ومزوّدها، وربط الموظف بتيليجرام وصفحة البوت.
  - الفني الميداني بلا إنترنت (`FieldMode.kt` و`core/field/`).
  - الاستيراد الذكي (`SmartImport.kt`)، وترتيب الباقات، وضبط الاستهلاك، وهدف الموزع وكشفه.
  - أدوات الخريطة والعرض ثلاثي الأبعاد، و«صفحتي» مع المعاينة والتحديد بالنقر.
- **الإخفاء على خادم أقدم:** كل ميزة خلف مفتاحها في `MobileController::FEATURES` (`s.has("gdrive")`، `field`، `smart_import`، `map_tools`، `page_preview`، ...). جُرّبت 46 شاشة على خادم 2.8.0 محلي: لا خطأ، والناقص مخفي.
- **الخادم 2.9.0:** بلا ترحيل. مفحوص بتثبيت جديد، وبتحديث نسخة 2.8.0 فيها بيانات، وبمقارنة 137 رداً حقلاً بحقل مع 2.8.0: لا حقل ناقص ولا نوع متغيّر، فالتطبيقات المنشورة (3.0.1 والويندوز 1.1.0) تبقى تعمل.
- **فحص نسخة R8 (3.1.0، رقم البناء 310):** 578 صنف بيانات بقي لكل منها `$$serializer`، و`PickBridge.picked` بقي معه `@JavascriptInterface`، و`page_pick.js` داخل الملف، و`https://madix.org` في الـ dex بلا عنوان خادم محلي («127.0.0.1» فيه نص في صفحة RADIUS). الحجم نحو 6.7 ميغابايت.
- **الويندوز 1.1.0:** ما زال يحسب الأحجام على 1000 (`windows/src/main/kotlin/com/madixnexus/desktop/core/Format.kt`) فيظهر 10 GB كأنه 10.7، وتنقصه ميزات 2.9.0. هذا للإصدار القادم منه.
- **لم يُجرَ هنا** (لا هاتف ولا محاكٍ: لا KVM)، ويُطلب من المستخدم تجربته على هاتفه بعد التثبيت:
  - البصمة، والموقع على الخريطة، والتقاط الصور في زيارة الفني، وصوت غرفة التحكم.
  - الربط الحقيقي بـ Google Drive والرجوع إلى التطبيق، وربط تيليجرام.
  - زيارة فني بوضع الطيران ثم عودة الشبكة.
  - سلاسة الخريطة ثلاثية الأبعاد، و«تحديد بالنقر» على صفحته الحقيقية.
  - وعلى الخادم: التحديث على Ubuntu حقيقي، وأجهزة MikroTik حقيقية.

## 6. ما اكتمل

- كل ما في هذه القائمة من 3.0.1، وفوقه ما في المهمة 8.
- الدخول بكلمة المرور والبصمة، القفل، اختيار الشبكة، والتحقق الثنائي.
- الرئيسية.
- البحث الشامل، والمساعد الذكي مع أوامره.
- **الكروت:** القائمة، التفاصيل، التوليد، المراقبة، الدفعات، والاستعلام.
- **إدارة الكروت:** الفئات (إضافة وتعديل وحذف وترتيب ومزامنة)، الحسابات الخاصة، الاستيراد، مختصر الأرقام، وإعدادات الكروت والمشتركين.
- **المشتركون:** المشتركون مع الموقع على الخريطة، الباقات، والمناطق.
- **المبيعات:** المبيعات، الموزعون، وبيع جديد.
- **الشبكة:**
  - إدارة MikroTik: إضافة، تعديل، معالج الربط، و16 قسماً حياً.
  - المتصلون، وسجل الجلسات.
  - الخريطة ببلاطات حقيقية كالموقع (شوارع وقمر صناعي)، والأبراج والمواقع.
  - الأنفاق الآمنة.
  - الطاقة، والانقطاعات.
  - الاستهلاك، والأجهزة.
  - فحص الكابلات.
- **التشغيل:** التقارير والحصاد السنوي، التنبيهات، الصيانة، المصاريف، المخزون، والرسائل القصيرة وإعداداتها.
- **Hot Spot:** الربط، سجل الدخول، الإعلانات، الإعدادات، ومصمم صفحة الدخول (الجاهزة وصفحتي والنشر).
- **الإدارة:** الموظفون، السجل، المهام الخلفية، بوت تيليجرام، إعدادات النظام، النسخ الاحتياطي، وحالة الخادم.
- **المنصة:** شريط الاشتراك والإعلانات، رسائل المشتركين، الدعم، الاشتراك وطلب التحويل، الفواتير PDF، وشاشة الحساب المتوقف.
- **الطباعة والتصدير:**
  - طباعة الكروت بقوالب الموقع (PDF أصلي مطابق لطباعة الموقع)، ومصمم القوالب.
  - الطباعة من الدفعة والكروت المحددة والكرت والبيع والباقات.
  - تصدير Excel/CSV للكروت والمشتركين والمبيعات والتقارير.
  - طباعة التقارير PDF.
- الإعدادات والحساب والأمان.
- **الوضع الفاتح الافتراضي** بالتصميم الجليدي الزجاجي (3.2.0)، مع ثيم يتبعه الدخول والقفل وشاشة الإقلاع.
- **الجودة (3.1.0):** Lint بلا ملاحظات، والبناء بلا تحذيرات، و256 اختباراً ناجحة، وجولة 158 لقطة بالوضعين بلا نص مقصوص.
- **الإصدار:** المثبّت 2.9.0، وأندرويد 3.1.0 موقّع في `release/`، والويندوز 1.1.0، وREADME عربي.

نسبة الإنجاز التقريبية عند التسليم: 100% من 3.1.0. ما بعدها: تجربته على هاتف حقيقي (القائمة آخر المهمة 8)، ونقل حقول النص إلى `TextFieldState` (انظر «مطبّات معروفة»)، وإصدار ويندوز يلحق 2.9.0.

## 7. سجل التسليم

| التاريخ | الجلسة | آخر commit | ملاحظات |
|---|---|---|---|
| 2026-12-06 | الأولى (فرع `ccr-07618ce5-41a088`) | `448e167` | اكتمل فحص الكابلات وأدوات التطوير وهذا الملف. التالي: المهمة 1 (الوضع الفاتح) |
| 2026-12-06 | الثانية (فرع `claude/android-app-continuation-jcfx15`) | `8585228` | اكتملت المهمة 1 (الوضع الفاتح) مع جولة لقطات لـ 44 شاشة واختبار التفاف النص العربي. التالي: نقل تعديلات الخادم فوق 2026.12.05-8b28fb16 ثم المهمة 2 |
| 2026-12-06 | الثانية | `7abc5fc` | دمج المثبّت 2026.12.05-8b28fb16 (صفحات الخصوصية وتشخيص واتساب)، ونقل باتش الخادم فوقه والتحقق منه على نسخة نظيفة. التالي: المهمة 2 |
| 2026-12-06 | الثانية | `7b24022` | اكتملت المهمة 2 (إدارة الكروت: الفئات، الحسابات الخاصة، الاستيراد، مختصر الأرقام، إعدادات الأقسام) مع اختبار تكامل مقابل الخادم المحلي وجولة 52 شاشة. التالي: المهمة 3 |
| 2026-12-06 | الثانية | `fdb10b9` | تذييل المنتج فوق الشريط السفلي (`b5b67c3`)، وإنشاء الحسابات من الموقع فقط عبر رابط في شاشة الدخول يفتح madix.org/signup في المتصفح. التالي: إكمال المهمة 3 (شاشات الهوت سبوت ثم تيليغرام والإعدادات والنسخ الاحتياطي وحالة الخادم) |
| 2026-12-06 | الثانية | `1bb409d` | اسم المنتج «Madix Nexus» كما يكتبه المستخدم، وتصميم أرتب لشاشة الدخول (اسم بوزنين وتدرّج يسري، بطاقة بحافة مضيئة، توزيع متوازن للمسافات). التالي: إكمال المهمة 3 |
| 2026-12-06 | الثانية | `2e3349d` | المهمة 3 قيد العمل (~60%): شاشات Hot Spot (الربط، سجل الدخول، الإعلانات ونموذجها، معاينة الصفحة الجاهزة)، تيليجرام، إعدادات الانقطاعات، إعدادات النظام، النسخ الاحتياطي، وحالة الخادم. تُبنى بلا أخطاء و36 اختباراً ناجحة، لكنها غير موصولة بعد. التالي: `LoginPageScreen` ثم التوصيل والاختبارات (التفاصيل في قسم المهمة 3) |
| 2026-12-06 | الثالثة (فرع `ccr-07618ce5-41a088`) | `d5ffa9b` | اكتملت المهمة 3: مصمم صفحة الدخول (الجاهزة وصفحتي والنشر)، وتوصيل كل الشاشات الجديدة، والمناطق مع عدد أجهزة MikroTik. الاختبارات 46/46 ناجحة بدخول واحد مشترك (`LocalServer`). التالي: المهمة 4 (الملاحظات في قسمها). ابدأ من فرع `ccr-07618ce5-41a088` |
| 2026-12-06 | الرابعة (فرع `claude/android-app-continuation-jcfx15`) | `bd9e086` | اكتملت المهمة 4 (ميزات المنصة): شريط الاشتراك والإعلانات، رسائل المشتركين، الدعم، الاشتراك وطلب التحويل، فواتير PDF أصلية، وشاشة الحساب المتوقف. الاختبارات 54/54 ناجحة، والبناء بلا أخطاء ولا تحذيرات. التالي: المهمة 5 (الطباعة والتصدير، والأساس في `core/Pdf.kt`). ابدأ من فرع `claude/android-app-continuation-jcfx15` |
| 2026-12-06 | الرابعة | `783b2b6` | اكتملت طباعة الكروت: شاشة الطباعة ومصمم القوالب، والرسم مطابق لطباعة الموقع بالبكسل، ومولّد QR منقول من مكتبة الموقع (1643 نصاً متطابقة)، وروابط الخط. الاختبارات 69/69 ناجحة. التالي: نقاط الدخول والتصدير (5c) |
| 2026-12-07 | الرابعة | `0b180ef` | نقاط الدخول للطباعة والتصدير: صفحة الدفعة كاملة، وطباعة الكروت المحددة أو كل نتائج البحث وبيعها وتصديرها، وطباعة كرت، وطباعة عملية بيع وتصديرها، وتصدير المشتركين، وفلاتر الدفعات. باتش الخادم: سطر الإجمالي في تصدير التقارير. الاختبارات 62/62 ناجحة (دون اللقطات). التالي: تصدير التقارير وطباعتها ثم اختبارات 5c |
| 2026-12-07 | الرابعة | `c207e34` | اكتملت المهمة 5: طباعة التقارير PDF بتنسيق الموقع وتصدير جداولها (`8967d5c`)، واختبار صفحة الدفعة، ولقطات الدفعة والطباعة والمصمم والبيع. البناء الكامل (`--rerun`) صار بلا تحذيرات بعد إصلاح 40 تحذيراً قديماً كان البناء التزايدي يخفيها. الاختبارات 78/78 ناجحة دون تخطٍّ. التالي: المهمة 6 (lintDebug والجولة الكاملة) ثم المهمة 7 (الإصدار) |
| 2026-12-07 | الرابعة | `1950491` | اكتملت المهمة 6: Lint بلا ملاحظات (الإصلاحات والاستثناءات المقصودة مع أسبابها في قسم المهمة 6)، وجولة 80 شاشة بالفاتح والداكن رُوجعت كلها بالنظر بلا نص مقصوص، والبناء الكامل بلا تحذيرات، والاختبارات 78/78. التالي: المهمة 7 (الإصدار) |
| 2026-12-07 | الرابعة | `ec09d3f` | اكتملت المهمة 7 (الإصدار): التطبيق 3.0.0 موقّعاً بمفتاح جديد سُلِّم للمستخدم (`release/Madix-Nexus-3.0.0.apk`، ورابطه في README)، والمثبّت 2026.12.07-7abe4431 بالخادم المعدّل مع `dev/build_payload.py`، وREADME عربي. روابط التحميل والتحديث والرجوع جُرِّبت من GitHub وتطابقت بصماتها. لم يُجرَّب التطبيق على هاتف حقيقي. التالي: ملاحظات المستخدم بعد التجربة |
| 2026-12-07 | الرابعة | `6d5c8bd` | 3.0.1 قيد العمل (ملاحظات المستخدم): الخادم madix.org، القائمة الجانبية افتراضياً مع خيارها في الإعدادات وزر ☰ العائم، إصلاح الإجراءات السريعة («MikroTik» بدل «مهمة»)، انتقالات انزلاق كامل بلا تصغير وسحب رجوع يتبع الإصبع، والتذييل سطر واحد تحت الشريط مع رابطي الخصوصية والشروط. البناء الكامل بلا تحذيرات، والاختبارات 78/78، وLint بلا ملاحظات. التالي: الخريطة ببلاطات حقيقية، ثم ملف 3.0.1 الموقّع وREADME |
| 2026-12-07 | الرابعة | `5802062` | اكتمل 3.0.1: الخريطة ببلاطات حقيقية كالموقع (شوارع OpenStreetMap وقمر صناعي Esri، ومخزن بلاطات بعميل منفصل)، ونقل الجلسة والبصمة من خادم 3.0.0 إلى madix.org، والتطبيق الموقّع `release/Madix-Nexus-3.0.1.apk` بدل 3.0.0 مع README. البناء الكامل بلا تحذيرات، والاختبارات 89/89 دون تخطٍّ، وLint بلا ملاحظات، وجولة 86 شاشة. رابط التحميل جُرِّب من GitHub وتطابقت بصمته. لم يُجرَّب على هاتف حقيقي. التالي: ملاحظات المستخدم بعد التجربة |
| 2026-12-13 | الخامسة (فرع `claude/admiring-noether-1gql5c`) | `759d85b` | العمل انتقل إلى الموقع بطلب المستخدم. مثبّت `2026.12.13-acccc8ec`: رمز بوت تيليجرام مخفي، والتنبيه الفوري للانقطاع بتيليجرام والرسائل النصية مع التصعيد ورسالة العودة، مطفأ افتراضياً. اختُبر محلياً بمحاكيات تيليجرام والرسائل وبالمهمة المجدولة الحقيقية. التالي: خطوة المستخدم التالية |
| 2026-12-13 | الخامسة (فرع `claude/admiring-noether-1gql5c`) | `6c08e98` | مثبّت `2026.12.13-393b7667`: مراقبة جودة الروابط لكل برج (الإشارة وping والفقد، سجل ورسم بياني، حدود عامة وخاصة)، وتنبيه تراجع الجودة بتيليجرام والرسائل النصية، مطفأ افتراضياً. اختُبر محلياً بمحاكي RouterOS ومحاكيات الرسائل، وبتثبيت جديد. التالي: خطوة المستخدم التالية |
| 2026-12-13 | الخامسة (فرع `claude/admiring-noether-1gql5c`) | `3b4f56f` | مثبّت `2026.12.13-49ff17c8`: النسخ الاحتياطي على Google Drive (ربط لكل شبكة، رفع مجدول بعدد نسخ، استرجاع)، والتقارير الذكية (مقارنة بالشهر الماضي، الربح لكل برج، الفئات الأكثر مبيعاً، من لم يجدد، من ينتهي قريباً، ملاحظات)، وتعديلات القائمة الجانبية. اختُبر محلياً بمحاكٍ لـ Google وبتثبيت جديد، ولم يُجرَّب Google الحقيقي. التالي: خطوة المستخدم التالية |
| 2026-12-14 | الخامسة (فرع `claude/admiring-noether-1gql5c`) | `94b6b3b` | مثبّت `2026.12.14-b25f51ca`: الرسائل النصية مثل الكاشير (الدولة والمزود، تبويبات، قوالب، تشغيل وإيقاف)، ورسائل المنصة التلقائية في سجل المسؤول، وإزالة التذييل من الدخول والتسجيل، ورابط cashier.madix.org، وRADIUS عبر User Manager (الكروت والمشتركون والسرعات والمدة والحجم وجلسة واحدة والتشغيل المحلي المؤقت عند انقطاع السيرفر)، ورقم الإصدار في القائمة الجانبية. اختُبر محلياً بمحاكي RouterOS وUser Manager ومحاكيات الرسائل، وبتثبيت جديد وتحديث من الإصدار السابق. لم يُجرَّب RADIUS على أجهزة حقيقية. التالي: خطوة المستخدم التالية |
| 2026-12-14 | الخامسة (فرع `claude/admiring-noether-1gql5c`) | `12f5ad6` | مثبّت `2026.12.14-83d8bc5a`: تصميم «الفيروز» (بطاقة بيضاء بأرقام حيّة أعلى القائمة الجانبية، وأيقونات فيروزية، وكبسولة ممتلئة؛ الافتراضي كما هو)، وترتيب لوحة التحكم ولوحة المسؤول بالضغط المطوّل والسحب بدل زر «تخصيص»، والدخول ثلاثة أيام للموظفين والمسؤولين (ترحيل 30). اختُبر محلياً في المتصفح (الفأرة واللمس ولوحة المفاتيح، وكل الصفحات بالتصميمين واللغتين) وبتثبيت جديد. التالي: خطوة المستخدم التالية |
| 2026-12-14 | الخامسة (فرع `claude/admiring-noether-1gql5c`) | `36174e3` | مثبّت `2.4.0` (أول رقم إصدار بسيط، من `APP_VERSION`): القائمة الجانبية الجديدة على كل التصاميم بألوانها (الشبكة والأقسام، والبحث بـ «/»، والشارات الحيّة، وسطر المستخدم مع الإصدار)، وبطاقات لوحة التحكم الحديثة للشبكة والمسؤول مع خيار الكلاسيكية، ولون شريط المتصفح من التصميم، ومفتاح ألوان وخط التصميم لصفحة الهبوط، ووضوح النص في كل النظام. بلا ترحيل. اختُبر محلياً في المتصفح (كل الصفحات باللغتين على الجوال والكمبيوتر) وبتثبيت جديد. التالي: خطوة المستخدم التالية |
| 2026-12-14 | الخامسة (فرع `claude/admiring-noether-1gql5c`) | `324100d` | مثبّت `2.4.1`: الزوايا تتغيّر في كل النظام («حادّة» أوضح، والزوايا الثابتة تتبع الخيار)، وصفحة التصاميم تعرض التغيير فوراً مع شريط «لم يُطبَّق بعد» و«تراجع»، وضباب ناعم على أطراف القائمة بدل الظل، وفروع منحنية للأقسام المفتوحة، واختيار «لون صفحة الهبوط» (سماوي). بلا ترحيل. اختُبر محلياً في المتصفح وبتثبيت جديد. التالي: خطوة المستخدم التالية |
| 2026-12-14 | الخامسة (فرع `claude/admiring-noether-1gql5c`) | `601714c` | مثبّت `2.4.2`: العملة المكتوبة اختصاراً بحروف عربية («ر.س» و«د.أ») تظهر كما كُتبت في الواجهة الإنجليزية، وأرقام لوحة صفحة الهبوط الداكنة لا تُقص عمودياً |
| 2026-12-15 | الخامسة (فرع `claude/admiring-noether-1gql5c`) | `ceee5b4` | مثبّت `2.5.0`: الفواتير والعقود، وعمولات الموزعين وأهدافهم، وحرارة أجهزة MikroTik، والدخول إلى الأجهزة، وخطوط الإنترنت مع التحويل التلقائي (مطفأ افتراضياً). الباقي من طلب المستخدم: فلترة المحتوى، وأوامر تيليجرام، والتقرير الشهري، وشاشة غرفة التحكم، وحاسبة «لو». |
| 2026-12-16 | السادسة (فرع `claude/admiring-noether-1gql5c`) | (هذا الرفع) | مثبّت `2.6.0`: الشبكة الآمنة (مطفأة افتراضياً لكل جهاز)، وأوامر تيليجرام للموظفين المربوطين، والتقرير الشهري PDF على تيليجرام، وغرفة التحكم، وحاسبة «لو». اختُبر محلياً على المحاكيات، وبتثبيت جديد وتحديث من 2.5.0. لم يُفحص الشكل بمتصفح حقيقي (لا متصفح في الجلسة). |
| 2026-12-18 | فرع `codex/madix-2.6.1-fixes` | `411fb18` | مثبّت `2.6.1` وحزمة الاختبار الأصلية في `release/`، والفروق عن 2.6.0 في `dev/server-2.6.1.patch`. |
| 2026-12-18 | فرع `codex/madix-2.6.1-fixes` | (هذا الرفع) | مثبّت `2.6.2` يخفي الشريط الإضافي عند عرض الفروع في القائمة الجانبية. فُحصت القائمة محلياً في Chromium بالاتجاهين. فروق الخادم عن 2.6.1 في `dev/server-2.6.2.patch`. ابدأ من هذا المثبّت، فهو يتضمن الإصلاحين. |
| 2026-12-19 | فرع `claude/madix-2.7.0-fixes` | (هذا الرفع) | مثبّت `2.7.0` من `2.7.0-rc2`: نوافذ بطاقات لوحة التحكم، والزر العائم للجوال فقط ومطفأ افتراضياً، وبلاطات الخريطة (`Referrer-Policy`)، والتفعيل التدريجي لا يرتبط بالإصدار ويعلّق بعد ثلاثة أخطاء، ومركز المتابعة بمكوّنات النظام بلا «هوية الشبكة»، واختبار الاستعادة من لقطة واحدة، والمساحات الفاضية والأعمدة الثابتة، والتبويبات داخل الصفحة مع خيار في التصاميم، والقائمة الملتصقة بزوايا حادة، والواجهة الإنجليزية. فُحص محلياً في Chromium بالعربي والإنجليزي، جوال وكمبيوتر، وتثبيت جديد على 8091. الفروق عن rc2 في `dev/server-2.7.0.patch`. |
| 2026-12-19 | فرع `claude/madix-2.7.0-fixes` | `0f3efd6` | مثبّت `2.7.1`: حالة «لا توجد بيانات» بدائرة هادئة وإطار رفيع حول الأيقونة، بلا النقاط وعلامة «+» والارتداد (`--empty-art` و`empty-in` في `app.css`). بطلب المستخدم: «بدي شي رسمي». الفروق في `dev/server-2.7.1.patch`. |
| 2026-12-19 | فرع `claude/madix-2.7.0-fixes` | (هذا الرفع) | مثبّت `2.7.2` (بلا ترحيل): خلفية «أبيض سادة» افتراضياً (REV 5 يفرضها حتى يحفظ المسؤول التصاميم، والخلفيات القديمة تتحوّل إلى ملمس)، ثلاثة عشر ملمساً من الكاشير، منزلق حجم النص 90–125% عبر `--fs` (حقول الجوال لا تقل عن 16px)، بطاقات الكثافة والحركة، زر × لبطاقة الأرقام في القائمة الجانبية مع إرجاع ومفتاح في «حسابي»، تذييل «مسارات الشبكة» أسفل الشاشة، إعلانات المنصة كما كُتبت في الواجهة الإنجليزية. باقٍ: بطاقات تنزل وحدها على سطر حين تظهر القائمة الجانبية (صف أرقام «مراقبة الطاقة»، منافذ «فحص الكابلات»). |
| 2026-12-24 | أندرويد 3.1.0 (فرع `claude/madix-android-3.1.0`) | `544376f` | قيد العمل: نُقلت من الويندوز صفحات 2.8.0 كلها (الخطوط، الجودة، RADIUS، الشبكة الآمنة، الدخول إلى الأجهزة، المسارات، غرفة التحكم، مركز المتابعة، الفواتير، العمولات، حاسبة «لو»، نوافذ تفاصيل اللوحة)، والأيقونات بنظام واحد بلونين. الاختبارات 123 بلا فشل. التالي: واجهات الخادم 2.9.0 وشاشات المجموعة الثالثة (Google Drive، التنبيه الفوري والحرارة، مزوّد الرسائل، ربط تيليجرام، العمل الميداني بلا إنترنت) |
| 2026-12-24 | أندرويد 3.1.0 (فرع `claude/madix-android-3.1.0`) | `1f4882f` | كود الخادم `2.9.0` (قيد العمل، بلا ترحيل): واجهات التطبيق للنسخ إلى Google Drive، والتنبيه الفوري والتصعيد وحدود الحرارة، ومزوّد الرسائل وبلده، وربط الموظف بأوامر تيليجرام مع التقرير الشهري PDF، وزيارات الفني الميداني، وملاحظات التقارير الذكية. الفروق عن `2.8.0` في `dev/server-2.9.0.patch` (المثبّت لم يُبنَ بعد). `dev/google_mock.py` محاكي Google على المنفذ 8097. التالي: شاشات هذه الميزات في التطبيق |
| 2026-12-24 | أندرويد 3.1.0 (فرع `claude/madix-android-3.1.0`) | `c3c7758` | شاشات إعدادات الموقع في التطبيق: التنبيه الفوري والتصعيد وحدود الحرارة، ومزوّد الرسائل وبلده، وربط الموظف بتيليجرام وصفحة البوت، والنسخ إلى Google Drive |
| 2026-12-24 | أندرويد 3.1.0 (فرع `claude/madix-android-3.1.0`) | `e48ed48` | «الفني الميداني» بلا إنترنت: المهام محفوظة على الجهاز مشفّرة، والزيارات (ملاحظة وصورة وقطعة) تنتظر الاتصال وتُرسل مرة واحدة بإيصال ثابت؛ الزيارة المرفوضة لا تُعاد إلا بطلب الفني. تقارير الزيارات في صفحة المهمة، ونصوص لا يقلبها اختلاف الاتجاه |
| 2026-12-24 | أندرويد 3.1.0 (فرع `claude/madix-android-3.1.0`) | `ff12549` | الاستيراد الذكي للمشتركين (لصق أو صور الدفتر ثم مراجعة وحفظ)، وترتيب الباقات والأصناف والإعلانات بلوحة سحب واحدة (`OrderSheet`)، وضبط كشف الاستهلاك، وهدف الموزع وإعفاؤه من العمولة وتصدير كشفه. **إصلاحان:** سرعة المستخدم في صفحة الاستهلاك كانت سرعة الجهاز كله (الخادم)، وأمر ضاع رده بانقطاع النت يُعاد بمفتاحه نفسه فلا يتكرر البيع أو الدفعة (`ApiClient.once`) |
| 2026-12-24 | أندرويد 3.1.0 (فرع `claude/madix-android-3.1.0`) | `dd3b849` | أدوات الخريطة كلها في التطبيق: الطبقات ودلالة ألوانها، والبحث، والاستهلاك (آخر 24 ساعة)، وإعادة تشغيل اليوم، ومكاني، وإضافة موقع أو جهاز MikroTik أو راوتر أو رابط من الخريطة، وتحريك العناصر مع تراجع، وحفظ العرض الافتراضي، ومرور الروابط حياً. الشاشة في `Map.kt` ورسمها في `MapDraw.kt` وبطاقاتها ونوافذها في `MapTools.kt`. **إصلاح:** خريطة غرفة التحكم لم تكن تُفتح على الشبكة. الخادم: `GET map/live`، و`map/options` يعيد عرضاً دائماً مع `saved`. بيانات التجربة: `php dev/seed-map.php /srv/madix` |
| 2026-12-25 | أندرويد 3.1.0 (فرع `claude/madix-android-3.1.0`) | `5483443` | «صفحتي» في التطبيق كالموقع: معاينة كل ملف في المجلد كما يراه الزبون، و«تحديد بالنقر» لحقل الكود وزر الدخول داخل الصفحة (`PageView.kt` وسكربت `res/raw/page_pick.js`، بقواعد `hotspot-page.js` نفسها). الصفحة في WebView معزول: من نصّها لا من رابط، وسكربتاتها موقوفة أثناء التحديد. صفحة للتجربة في `dev/own-page` (تُضغط وتُرفع). واختصارات النواة يختارها المستخدم ويرتبها (`ui/shell/Quick.kt`). الخادم: `GET hotspot/page/custom/source` و`custom/preview` |
| 2026-12-25 | أندرويد 3.1.0 (فرع `claude/madix-android-3.1.0`) | `3c6ea48` | صفحة الدخول: زر الرجوع يعود خطوة بدل إغلاق التطبيق، وقائمة الشبكات تبقى بعد تدوير الشاشة. **إصلاحان:** من له الاسم وكلمة المرور نفساهما في أكثر من شبكة لم تكن تظهر له القائمة في أي تطبيق (الخادم كان يرسلها مع `ok=false`؛ بعد 2.9.0 تعمل في الويندوز 1.1.0 وأندرويد 3.0.1 أيضاً)، والأرقام العربية والفاصلة العشرية في الحقول الرقمية تُحوَّل عند الكتابة (`core/Digits.kt`) لأن الخادم يقرأ «12٫5» صفراً. اختبارات: `LoginTest`، `DigitsTest` |
| 2026-12-25 | أندرويد 3.1.0 (فرع `claude/madix-android-3.1.0`) | `5638bf3` | **ترتيب الكلمات والأرقام في كل التطبيق:** جمل الخادم تمر بقاعدة واحدة (`Fmt.prose` ونوع الحقل `Prose` في `core/Prose.kt`): التاريخ والنسبة ورقم المهمة والمبلغ بالشكل نفسه في كل الصفحات، ولا يقلبها اختلاط العربي باللاتيني (سببه خطأ في `AndroidBidi` مع العزل المتداخل). الجولة تكتب `order.txt` (كلمات ظهرت بغير ترتيبها) بجانب `truncated.txt` (نص مقصوص). الخادم: أسماء عربية لـ28 عملية كانت تظهر برموزها في سجل العمليات |
| 2026-12-25 | أندرويد 3.1.0 (فرع `claude/madix-android-3.1.0`) | `fe2329d` | **الخريطة ثلاثية الأبعاد** من زر «3D» على الخريطة: المواقع أعمدة يرتفع كل منها بعدد المتصلين فيه، بإصبع للتحريك واثنين للتكبير والتدوير والميل، وبوصلة تعيد الشمال لأعلى، والبطاقات نفسها بالضغط. الهندسة في `core/map/Tilt.kt` والرسم واللمس في `MapSpace.kt`، على كاميرا الخريطة المسطّحة نفسها. وعلى هاتف بالعرض تقف البطاقة بجانب الخريطة (`MapStage.low`). اختبارات: `TiltTest`، `MapSpaceTest`، وصور الهاتف بالعرض `LandShots` |
| 2026-12-25 | أندرويد 3.1.0 (فرع `claude/madix-android-3.1.0`) | `009be5b` | إصلاحات من مراجعة صور الشاشات كلها بالوضعين: **الأرقام كما في الموقع** (الأحجام بوحدة 1024، المبالغ بمنزلتين إن كان فيها كسر، التقريب نصف إلى أعلى)، ومحاور الرسوم بأرقام مستديرة (`nice`، `niceBytes`، `ChartScale.ticks`) في الشاشة وملف PDF. القوائم تبقى مكانها عند الرجوع من صفحة تفاصيل، والتحديث الدوري (`tick`) لا يقطع قراءة جارية، والنماذج تمتلئ بما حفظه الخادم. رمز بوت تيليجرام المحفوظ يظهر نقاطاً مع خيار إزالته. حقلان في سطر واحد (`FieldPair`) يصيران فوق بعضهما على الهاتف. اختبارات: `LoaderTest`، `SettingsFormsTest`، `SettingsFlowTest`، ومحور الرسم في `ReportPdfTest`. ملاحظة: تطبيق الويندوز 1.1.0 ما زال يحسب الأحجام على 1000 (`windows/.../core/Format.kt`) فيظهر 10 GB كأنه 10.7 |
| 2026-12-25 | أندرويد 3.1.0 (فرع `claude/madix-android-3.1.0`) | `26ed9b4` | **تدوير الهاتف والشاشات القصيرة:** ما كُتب في النماذج يبقى بعد التدوير (النشاط لا يُعاد إنشاؤه: `configChanges` في البيان و `arabic()` في `MainActivity.kt`، والاختبار `RotationTest`). صفحة الدخول وشاشة القفل بالعرض كانت تنضغط حقولها وأزرارها بدل أن تتمرّر، والآن `Stretched` في `Scaffold.kt`. عنوان الصفحة وأزرار أسفلها مصمتة فلا يبين النص من خلفها (`LocalAfloat`). وعلى الخريطة تخرج الشبكة من تحت بطاقة الاستهلاك أو إعادة اليوم (`MapStage.cover`). الفحص: 253 اختباراً، و Lint بلا ملاحظة، ومراجعة كل الصفحات بالعين بمقاس اللوحي والهاتف بالعرض |
| 2026-12-25 | أندرويد 3.1.0 (فرع `claude/madix-android-3.1.0`) | `0ab6800` | مثبّت الخادم `2.9.0` (بلا ترحيل، SHA-256 `bfbc7d5c…`)، ورقم التطبيق 3.1.0 (310). `dev/local-server.sh start` يشغّل المحاكيات الأربعة. أمر التحديث المثبّت على هذا الـ commit في README |
| 2026-12-25 | أندرويد 3.1.0 (فرع `claude/madix-android-3.1.0`) | `e491c31` | `dev/release-apk.sh` يبني ويوقّع وينشر، ويقف عند أي مفتاح غير مفتاح النسخ المنشورة، و`.gitignore` في الجذر يمنع رفع المفاتيح. الشريحة المختارة في سطور الفلاتر تظهر وحدها دون تحريك الصفحة (`ChipTrack.kt`). README وهذا الملف على 3.1.0 و2.9.0. **التالي:** توقيع الملف بمفتاح المستخدم (القسم 0.0) |
| 2026-12-25 | أندرويد 3.1.0 (فرع `claude/madix-android-3.1.0`) | (هذا الرفع) | جُرّب `dev/release-apk.sh` كاملاً بمفتاح تجريبي على نسخة جانبية: بنى ووقّع وحدّث README. ووقف عند غياب كلمة المرور، وكلمة خاطئة، ومفتاح آخر، ومفتاح داخل المستودع، وتعديلات غير مرفوعة. ويقف الآن أيضاً خارج أي فرع، لأن رابط README على اسم الفرع |
| 2026-12-25 | توقيع 3.1.0 (فرع `sohaib/amazing-clarke-9zgc6w`) | `1aecafe` | **`release/Madix-Nexus-3.1.0.apk` موقّع** بمفتاح النسخ المنشورة (رقم البناء 310، 6,648,041 بايت، SHA-256 `1cc686b8…`) من شيفرة `6e9b9ac` بلا تغيير، وشهادته هي شهادة 3.0.1 نفسها. رفض Maven Central التنزيل بـ 429، فاستُعملت مرآة Google بموافقة المستخدم على تلك الحاوية وحدها. لم يُجرَّب على هاتف حقيقي. التالي: ملاحظات المستخدم بعد التجربة |
| 2026-12-25 | توقيع 3.1.0 (فرع `sohaib/amazing-clarke-9zgc6w`) | `89fdf6e` | فحص شيفرة 3.1.0 بعد التوقيع: 256 اختباراً ناجحة بلا تخطٍّ (الجولة على الرئيسية فقط، `TOUR_ONLY=home`)، وLint بلا ملاحظة. رابط README نُزّل وطابقت بصمته الملف الموقّع. أُضيف إلى «مطبّات معروفة» ما يلزم الخادم المحلي الجديد قبل الاختبارات |
| 2026-12-25 | التصميم الجليدي الزجاجي (فرع `sohaib/amazing-clarke-9zgc6w`) | `2c2db6f` | **كل شاشات التطبيق بتصميم المستخدم الجديد** (3.2.0، رقم البناء 320، غير موقّعة): خلفية جليدية وبطاقات زجاج، وخط ثمانية للعناوين والأرقام، والشريط السفلي «القاع الدائري»، والقائمة الجانبية كقائمة الموقع (كل قسم يفتح أقسامه)، وصفحة دخول جديدة. الجولة صارت 214 لقطة بعد إضافة 53 كانت ناقصة، ومعها إصلاح ما كشفته: كلام مقطوع، وعناوين MAC وأرقام بإشارة كانت معكوسة. ولكل زر دائري اسم يقرؤه قارئ الشاشة. الفحوص: 275 اختباراً بلا فشل (6 منها هي الجولة وتُشغَّل وحدها)، وLint بلا ملاحظة، والجولة الكاملة فاتحاً وداكناً نجحت. لم تُجرَّب على هاتف حقيقي |
| 2026-12-25 | النوافذ الزجاجية (فرع `sohaib/amazing-clarke-9zgc6w`) | `ad8209d` | طلب المستخدم أن تكون الخلفية وراء كل نافذة زجاجاً لا تعتيماً أسود: **كل النوافذ والقائمة الجانبية واختصارات زر +** تموّه ما تحتها، وهي نفسها زجاج (القسم 2، «النوافذ»). معها إصلاح: نافذة تأكيد فوق لوحة مفتوحة كانت تختلط بكلامها، والتاريخ والساعة صارا بأشهر التطبيق وأيامه، والتنبيه يظهر داخل النافذة لا تحتها، وما طال من النوافذ يتمرّر على هاتف بالعرض. الفحوص: 276 اختباراً نجحت بلا فشل (12 أخرى هي أجزاء الجولة وتُشغَّل وحدها، ونجحت: 214 شاشة و126 نافذة فاتحاً وداكناً)، وLint بلا ملاحظة. سرعة التمويه على هاتف حقيقي لم تُجرَّب |
| 2026-12-25 | نسخة تجربة 3.2.0 (فرع `sohaib/amazing-clarke-9zgc6w`) | `4be346b` | `release/trial/Madix-Nexus-3.2.0-trial.apk` من شيفرة `4950d91` (6,932,484 بايت، SHA-256 `4542a6bf…`)، بمفتاح debug واسم «تجريبي Madix Nexus»، وتُثبَّت بجانب تطبيق المستخدم. فُحصت: الحزمة والمحاذاة، وخط ثمانية داخلها يُفك كما هو، و578 صنف بيانات بقي لها `$$serializer` (كما في 3.1.0)، و`PickBridge.picked`، والخادم `https://madix.org`، والمزوّدات باسمها هي. لا محاكي أندرويد في هذه البيئة (لا KVM)، فلم تُشغَّل على نظام حقيقي. (نسخة أولى في `3ded736` استُبدلت: ظل دائرة الاسم أسفل القائمة الجانبية كان مقصوصاً.) التالي: ملاحظات المستخدم وسرعة الزجاج على هاتفه، ثم التوقيع (0.0) |
| 2026-12-25 | مكتبة التصاميم والفيروزي (فرع `sohaib/amazing-clarke-9zgc6w`) | `761faaa` | قسم جديد في القائمة **«مكتبة التصاميم»**: معاينة حية ببيانات المستخدم في هاتف مصغّر، و«تجربة» على التطبيق كله بلا حفظ، و«اعتماد» مع «تراجع»، ومفضلة، وتصميم للنهار وآخر لليل. وأول تصميم فيها **الفيروزي** على كل الشاشات والنوافذ، بشريط سفلي بشكل شريط الجليدي لكن غير زجاجي. و**زر + ينفتح على قوس دائري** عنصراً بعد عنصر، ومع كل واحد هزة (`QuickArc.kt`). الفحوص: 285 اختباراً نجحت بلا فشل (12 أخرى هي أجزاء الجولة وتُشغَّل وحدها، ونجحت بالتصميمين فاتحاً وداكناً)، وLint بلا ملاحظة. السرعة والهزة وحركة تبديل التصميم لم تُجرَّب على هاتف حقيقي |
| 2026-12-25 | نسخة تجربة 3.2.0 الثانية (فرع `sohaib/amazing-clarke-9zgc6w`) | `5c97659` | `release/trial/Madix-Nexus-3.2.0-trial.apk` من شيفرة `761faaa` (6,981,804 بايت، SHA-256 `501ae991…`)، مكان السابقة وبشهادتها نفسها فتُثبَّت فوقها. فيها مكتبة التصاميم والفيروزي وقوس زر +. التالي: ملاحظات المستخدم (السرعة، والهزة، وحركة تبديل التصميم على هاتفه)، والتصاميم التي يختارها للمكتبة، ثم التوقيع (0.0) |
| 2026-12-25 | شغل غير مكتمل (فرع `sohaib/amazing-clarke-9zgc6w`) | (هذا الرفع) | **حفظ لشغل أوقفه المستخدم ليرى تصاميم أخرى، وليس تسليماً.** لا تُبنَ منه نسخة، ولا يُكمَل إلا بطلبه. فيه: شاشة الإقلاع المتحركة والصفحات التعريفية الثلاث (`ui/opening/`، مرة واحدة بعد التثبيت)، وزر الشمس والقمر المشترك (`DayNight.kt`) في رأس الرئيسية، وزر + عجلةً تُلفّ بالإصبع (`QuickWheel.kt` مكان `QuickArc.kt`). **المفحوص:** `:app:compileDebugKotlin` ينجح، ولا شيء غيره: لا اختبارات ولا Lint ولا صور. **الباقي:** `QuickArcTest` ما زال مكتوباً للقوس ويجب أن يُكتب للعجلة، واختبارات للإقلاع والصفحات والزر، والتأكد بالصور أن الجليدي لم يتغيّر، وتحديث أقسام هذا الملف. بعدها ثلاثة تصاميم للمكتبة بالترتيب: الياقوتي ثم الأرجواني ثم العاجي |
