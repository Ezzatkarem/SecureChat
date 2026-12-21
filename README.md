# SecureChat — مشروع IT431 (Network Programming)

تطبيق شات آمن على الشبكة المحلية (LAN) بلغة Java، من غير أي مكتبات خارجية.

## المميزات

- اتصال TCP بين السيرفر والعملاء، وكل عميل ليه Thread لوحده على السيرفر (Multithreading).
- الاتصال كله مشفر بـ SSL/TLS بشهادة متخزنة في Java KeyStore (زي محاضرة Secure Sockets بالظبط).
- تسجيل دخول باسم مستخدم، ورسالة للكل (Public Room)، وشات خاص 1:1، وجروبات.
- قائمة حية بالمستخدمين المتصلين (Online Users).
- إرسال واستقبال ملفات جوه الشات مع Progress Bar على الجهازين.
- رسائل صوتية: زرار **Record voice** بيسجل من المايك (WAV) ويبعتها في أي تاب، والطرف التاني يشغلها بزرار **Play** جوه الشات نفسه.
- فيديو: زرار **Send video** يبعت أي فيديو (mp4 / mov / avi / mkv / webm ...)، والطرف التاني يشغله بزرار **Play**.
- اكتشاف السيرفر تلقائيًا على الشبكة بـ UDP Multicast (زرار Find server on LAN).
- واجهة رسومية Swing بثيم غامق مصمم يدويًا: هيدر للغرفة، سايدبار للمستخدمين بأفاتار وألوان لكل اسم، فقاعات دائرية للرسائل (رسائلك بلون مختلف على اليمين)، وشريط إدخال بأزرار أيقونات.

## المتطلبات

1. JDK 17 أو أحدث (من موقع Oracle أو Adoptium) — `javac` لازم يكون في الـ PATH.
2. Maven اختياري مش مطلوب.

## التشغيل على Windows (خطوة بخطوة)

**1. توليد الشهادات (مرة واحدة بس):**
دوس دبل كليك على `scripts\generate-keys.bat`
ده بيعمل `keys\server.jks` (keystore بتاع السيرفر) و `keys\client.jks` (truststore بتاع العميل)، والاتنين باسوردها `securechat`.

**2. تشغيل السيرفر:**
دوس دبل كليك على `scripts\run-server.bat`
السكريبت بيعمل كومبايل للمشروع بـ javac في كل مرة (عشان تضمن إنه بيشغل آخر كود عندك) وبعدها هتشوف سطر: `SecureChat TLS server listening on port 5555`. سيب النافذة مفتوحة.

**3. تشغيل العميل (كل عميل في نافذة لوحده):**
دوس دبل كليك على `scripts\run-client.bat` — مرة لكل مستخدم، واكتب اسم مستخدم مختلف في كل نافذة.

في شاشة الدخول:
- دوس **Find server on LAN** عشان يلاقي السيرفر تلقائيًا (لو الأجهزة على نفس الشبكة)، أو اكتب IP السيرفر بنفسك.
- اكتب اسم المستخدم ودوس **Connect**.
- كرر الخطوة دي على جهاز تاني على نفس الشبكة أو في نافذة تانية على نفس الجهاز.

**ملاحظة:** مفيش داعي لـ Maven خالص، السكريبتات بتكومبايل بـ javac. لو نزّلت نسخة جديدة فوق الفولدر القديم، السكريبت هيكومبايل تاني أوتوماتيك فمش هتشغل كود قديم.

## الرسائل الصوتية والفيديو

**تسجيل صوت:**
1. افتح التاب اللي عايز تبعت فيه (Public أو شات خاص أو جروب).
2. دوس **Record voice** — أول دوسة تبدأ التسجيل، والزرار بيبقى **Stop (0:12)** والوقت بيتحدث.
3. دوس **Stop** تاني — الملف بيتبعت على طول، وبيظهر عندك وعند الطرف التاني كـ **VOICE** فيه مدته وزرار **Play** و **Save as...**.

**فيديو:**
1. دوس **Send video** واختار الفيديو من الجهاز.
2. بيتبعت بنفس طريقة الملفات (16 KB chunks + Progress Bar)، وبيظهر عند الطرف التاني كـ **VIDEO** فيه اسم الملف وحجمه وزرار **Play** و **Save as...**.

**أي ملف أو صورة أو فيديو بيوصلك:**
بيظهر كارت ثابت جوه الشات فيه اسم الملف وحجمه وزرار **Open** و **Save**، ويفضل موجود طول ما الشات شغال — تقدر تفتحه أو تنزّله تاني في أي وقت، مش لازم تحفظه أول ما ييجي. الصور بيظهر لها thumbnail صغير جوه الكارت (تدوس عليه يفتحها).

**ملاحظة مهمة عن الفيديو:** الـ JDK لوحده مفيهوش decoder للفيديو (JavaFX Media مش جزء من الـ JDK)، فزرار **Play** بيفتح الفيديو في مشغل الفيديو الافتراضي على ويندوز (Movies & TV أو VLC لو متسطب). الصوت بيتشغل جوه الشات نفسه لأن `javax.sound.sampled` جزء من الـ JDK.

الملفات المؤقتة للصوت والفيديو بتتخزن في `%TEMP%\securechat-media` وبتتشال مع الـ temp.

## بدون Maven

لو Maven مش متسطب، ممكن تعمل build وتشغل بـ JDK بس:

```
mkdir target\classes
javac -d target\classes src\main\java\com\securechat\common\Protocol.java src\main\java\com\securechat\server\ChatServer.java src\main\java\com\securechat\server\ClientHandler.java src\main\java\com\securechat\client\ChatClient.java src\main\java\com\securechat\client\Discovery.java src\main\java\com\securechat\client\ClientGUI.java
```

وبعدين شغل السيرفر:

```
java -Djavax.net.ssl.keyStore=keys\server.jks -Djavax.net.ssl.keyStorePassword=securechat -cp target\classes com.securechat.server.ChatServer 5555
```

والعميل:

```
java -Djavax.net.ssl.trustStore=keys\client.jks -Djavax.net.ssl.trustStorePassword=securechat -cp target\classes com.securechat.client.ClientGUI
```

## سكريبت العرض قدام الدكتور (5 دقايق)

1. **الشهادات:** ورّيه فولدر `keys` وقول إننا عملنا keystore بـ keytool، والسيرفر عنده الشهادة، والعميل بيثق فيها من الـ truststore.
2. **التشفير:** شغل السيرفر وعميلين، وقول إن أي حد هيتجسس على الشبكة (Wireshark مثلًا) مش هيشوف غير بيانات مشفرة لأن الاتصال كله TLS.
3. **الشات العام:** ابعت رسالة من عميل، هتظهر عند التاني في تاب Public.
4. **Online users:** ورّي إن القايمة على الشمال بتحدث لحظة دخول وخروج أي حد.
5. **الشات الخاص:** اختار اسم من القايمة ودوس Private chat وابعت رسالة.
6. **الجروبات:** دوس New group، سميها، واختار الأعضاء، وابعت رسالة للجروب.
7. **إرسال ملف:** دوس Send file في أي تاب، اختار ملف، وورّي الـ Progress Bar وهو بيتحرك، والطرف التاني بيسأله يحفظ الملف فين.
8. **رسالة صوتية:** دوس Record voice، اتكلم ثانيتين، دوس Stop — الرسالة بتظهر عند الطرف التاني بزرار Play ويشغلها قدامه. (اتأكد إن المايك شغال قبل العرض.)
9. **فيديو:** دوس Send video، اختار فيديو صغير، وورّي إنه بيوصل ويتشغل عند الطرف التاني.
10. **الاكتشاف التلقائي:** في شاشة الدخول دوس Find server on LAN وقول إن ده بيشتغل بـ UDP Multicast — العميل مش محتاج يعرف IP السيرفر.

## هيكل المشروع

```
SecureChat/
  pom.xml
  README.md
  docs/REPORT.md
  scripts/           (.bat و .sh للتوليد والتشغيل)
  keys/              (بتتعمل من generate-keys)
  src/main/java/com/securechat/
    common/Protocol.java        البروتوكول المشترك بين السيرفر والعميل
    server/ChatServer.java      السيرفر: SSLServerSocket + thread لكل عميل + multicast
    server/ClientHandler.java   معالجة رسائل كل عميل
    client/ChatClient.java      طبقة الاتصال والبروتوكول عند العميل
    client/Discovery.java       اكتشاف السيرفر بالـ multicast
    client/VoiceRecorder.java   تسجيل الصوت من المايك (javax.sound.sampled)
    client/AudioPlayer.java     تشغيل الرسائل الصوتية جوه الشات
    client/VideoPlayer.java     فتح الفيديو في مشغل النظام
    client/MediaFiles.java      مجلد الملفات المؤقتة + مدّة الصوت والأحجام
    client/ClientGUI.java       النافذة: بتوصل الأجزاء ببعض وبتدير الغرف
    client/ConnectScreen.java   شاشة الدخول (العنوان والبورت والاسم)
    client/ChatHeader.java      الشريط العلوي: اسم الغرفة وعدد المتصلين
    client/Sidebar.java         قائمة المتصلين على الشمال
    client/ChatPanel.java       تاب واحد: الرسايل والفقاعات وكروت الملفات
    client/Composer.java        شريط الإدخال والتسجيل والإرسال
    client/Theme.java           ألوان وخطوط الثيم الغامق
    client/Ui.java              مكوّنات الواجهة (فقاعات، أزرار، أفاتار، سكرول)
    client/Icons.java           الأيقونات (مايك، كاميرا، إرسال...) مرسومة بـ Java2D
```
