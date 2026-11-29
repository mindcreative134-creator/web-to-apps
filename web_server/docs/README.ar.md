<div align="center">

<img src="../assets/site-logo.jpg" alt="WebToApp" width="120" height="120" style="border-radius: 24px;">

# WebToApp

**حوّل أي موقع إلى تطبيق قابل للتثبيت خلال ثوانٍ.**

رابط واحد، ومنتجات نهائية لـ **iPhone / iPad · Android · Windows · macOS · Linux**.

[![عرض مباشر](https://img.shields.io/badge/Live_Demo-web-to-apps.vercel.app-c97953?style=for-the-badge)](https://web-to-apps.vercel.app)
[![الرخصة: MIT](https://img.shields.io/badge/License-MIT-1e1914?style=for-the-badge)](../LICENSE)
[![المنصات](https://img.shields.io/badge/Platforms-5-736357?style=for-the-badge)](#الميزات)

[English](../README.md) · [简体中文](README.zh.md) · [日本語](README.ja.md) · **العربية** · [Русский](README.ru.md) · [Español](README.es.md) · [Português](README.pt.md) · [Français](README.fr.md) · [Deutsch](README.de.md)

<img src="../assets/screenshot-1.png" alt="WebToApp" width="420">
<img src="../assets/screenshot-2.png" alt="WebToApp" width="420">
<br>
<img src="../assets/screenshot-3.png" alt="WebToApp" width="420">
<img src="../assets/screenshot-4.png" alt="WebToApp" width="420">

</div>

---

<div dir="rtl">

أدخل رابطًا، وخلال ثوانٍ تحصل على منتج نهائي يمكنك تثبيته ومشاركته واستخدامه كتطبيق.
نتيجة واحدة مُولّدة تغطي **iPhone / iPad وAndroid وWindows وmacOS وLinux**، وكلٌّ منها بحجم بضعة كيلوبايت فقط — لذا يُنزَّل ويُثبَّت في لحظة تقريبًا.

مفتوح المصدر · مجاني · بدون تسجيل. جرّبه مباشرة على **[web-to-apps.vercel.app](https://web-to-apps.vercel.app)**.

---

## الميزات

- **تحليل الموقع**: يجلب الصفحة المستهدفة ويستخرج الاسم ولون السمة والأيقونة، ويحصي الإعلانات وأدوات التتبع والنوافذ المنبثقة (تقديرات للعرض فقط).
- **التحزيم متعدد المنصات**: ينشئ حِزم التثبيت لخمس منصات دفعة واحدة
  - **Android** — حزمة WebView APK حقيقية قابلة للتثبيت (موقّعة بـ v1+v2+v3). يستخدم كل تطبيق **شهادة توقيع مخصّصة خاصة به**.
  - **iOS** — ملف تعريف Web Clip بصيغة `.mobileconfig`، مع توقيع CMS اختياري باستخدام شهادة من هيئة عامة ("تثبيت بدون توقيع").
  - **Windows / macOS / Linux** — مشغّلات خفيفة بأيقونة أصلية.
- **تبديل عنوان iOS ديناميكيًا**: يشير Web Clip إلى `/a/<id>/launch`، لذا يمكنك تغيير عنوان الوجهة على الخادم دون إعادة التثبيت.
- **السجل**: يُحفظ سجل الإنشاء لكل بصمة جهاز، مع إمكانية التصدير والاستيراد إلى أجهزة أخرى.
- **التنظيف التلقائي**: تُسترجع تلقائيًا التطبيقات التي لم تُزَر خلال 30 يومًا.
- **تفريغ Cloudflare R2 الاختياري**: تمر التنزيلات عبر شبكة CDN لتوفير عرض النطاق على الخادم الأصلي.
- **واجهة متعددة اللغات**: 9 لغات مدمجة (الإنجليزية، الصينية المبسطة، اليابانية، العربية، الروسية، الإسبانية، البرتغالية، الفرنسية، الألمانية)، تتبع لغة المتصفح تلقائيًا، مع تخطيط RTL للعربية. يمكن التبديل يدويًا من الزاوية العلوية.

## حجم التطبيق

كل حزمة هي مجرد نقطة دخول رفيعة إلى موقعك — لا تُضمِّن أي محتوى للموقع، لذا تُقاس المخرجات بالـ **كيلوبايت لا الميجابايت**. وتعتمد في الأساس على القشرة الخفيفة الأصلية لكل منصة: ‏APK بنمط WebView على أندرويد، وملف Web Clip على iOS، ومُشغّلات `.app` / `.bat` / `.desktop` تفتح متصفح النظام في وضع التطبيق على سطح المكتب.

مقيسة على بناء حقيقي (الأرقام تمثيلية ولا تكاد تتغير حسب الموقع):

<div dir="rtl">

| المنصة | الحزمة | الحجم النموذجي | المحتوى |
| --- | --- | --- | --- |
| Android | `android.apk` | **~21 كيلوبايت** | APK حقيقي قابل للتثبيت بنمط WebView (موقّع v1+v2+v3) |
| iOS / iPadOS | `ios.mobileconfig` | **~4 كيلوبايت** | ملف تكوين Web Clip |
| macOS | `macos.zip` | **~1.4 كيلوبايت** | حزمة `.app` (سكربت تشغيل + أيقونة) |
| Windows | `windows.zip` | **~1.2 كيلوبايت** | مُشغّل `.bat` + مساعد اختصار سطح المكتب + أيقونة |
| Linux | `linux.tar.gz` | **~0.7 كيلوبايت** | مدخل `.desktop` + سكربت تثبيت + أيقونة |

</div>

## التقنيات المستخدمة

- الخلفية: Python + FastAPI + Uvicorn
- الواجهة: HTML / CSS / JS خام (ملفات ثابتة يقدّمها الخادم مباشرة)
- سلسلة أدوات التحزيم: Android SDK ‏(aapt2 / d8 / apksigner / zipalign)، apktool، Pillow، openssl

## بنية المشروع

```
.
├── index.html              الصفحة الرئيسية
├── css/ js/ assets/        أصول الواجهة الثابتة
│   └── js/i18n.js          محرّك i18n خفيف
│       js/i18n.strings.js  ترجمات 9 لغات
├── server/
│   ├── main.py             تطبيق FastAPI والمسارات
│   ├── config.py           إعدادات متغيرات البيئة
│   ├── history_store.py    مخزن سجل الأجهزة (JSON)
│   └── engine/
│       ├── analyzer.py     تحليل الموقع
│       ├── distiller.py    إنشاء حِزم كل منصة (النواة)
│       ├── apk_builder.py  بناء وتوقيع Android APK
│       ├── mobileconfig_signer.py  توقيع ملف تعريف iOS
│       ├── storage.py      تفريغ Cloudflare R2
│       └── recipe.py       بيانات وصفات نموذجية
├── certs/                  مواد التوقيع (المفاتيح الخاصة لا تُرفع)
└── generated/              التطبيقات والبيانات المولّدة وقت التشغيل (لا تُرفع)
```

## البدء السريع

يتطلب Python 3.10 أو أحدث. يتطلب بناء حزمة Android APK وجود Android SDK و`apktool` (يتراجع تلقائيًا إلى حزمة PWA دون اتصال عند غيابهما).

```bash
# 1. أنشئ بيئة افتراضية وثبّت التبعيات
python3 -m venv venv
source venv/bin/activate
pip install -r server/requirements.txt

# 2. الإعداد (اختياري، لكل شيء قيم افتراضية)
cp .env.example .env
# عدّل .env حسب الحاجة

# 3. التشغيل
uvicorn server.main:app --host 127.0.0.1 --port 8000
```

افتح http://127.0.0.1:8000.

> لا حاجة لأي متغيرات بيئة للتطوير المحلي. عند النشر العام، اضبط `PUBLIC_BASE_URL`،
> وإلا فلن تتمكن أجهزة iPhone من فتح `localhost`. راجع [`.env.example`](../.env.example) للقائمة الكاملة.

## النشر

> دليل النشر الكامل في الإنتاج (systemd، Nginx، HTTPS، Android/iOS، R2) في **[DEPLOY.ar.md](DEPLOY.ar.md)**.

في الإنتاج، من الشائع تشغيله عبر systemd خلف وكيل عكسي Nginx:

```ini
# /etc/systemd/system/webtoapp.service
[Unit]
Description=WebToApp
After=network.target

[Service]
WorkingDirectory=/path/to/web-to-app
Environment=PUBLIC_BASE_URL=https://your-domain.com
ExecStart=/path/to/web-to-app/venv/bin/uvicorn server.main:app --host 127.0.0.1 --port 8000
Restart=always

[Install]
WantedBy=multi-user.target
```

لإعداد شهادة توقيع ملف تعريف iOS ("التثبيت بدون توقيع")، راجع [`certs/README.md`](../certs/README.md).

## ملاحظات أمنية

- تُقرأ جميع الأسرار (R2، Cloudflare، كلمات مرور التوقيع) من متغيرات البيئة؛ ولا يحتوي المستودع على أي بيانات اعتماد حقيقية.
- **مفاتيح التوقيع الخاصة (`certs/*.keystore` و`certs/app-keys/`) وبيانات التشغيل (`generated/`) مستبعدة افتراضيًا عبر `.gitignore` — لا تقم برفعها أبدًا.**
- يستخدم كل تطبيق Android مُولّد شهادة توقيع مستقلة خاصة به، ما يمنع الإبلاغ الجماعي عن بصمة الشهادة كبرنامج ضار، ويضمن إمكانية تحديث التطبيق نفسه في مكانه.

## الترخيص

[MIT](../LICENSE)

</div>
