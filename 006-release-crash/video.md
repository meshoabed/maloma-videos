<div dir="rtl" align="right">

<h1>006 · الـ debug شغال والـ release بيكراش؟</h1>

<ul>
  <li><b>العنوان:</b> الـ debug شغال والـ release بيكراش؟</li>
  <li><b>التاريخ:</b> 2026-12-14</li>
  <li><b>الحالة:</b> جاهز (مش منشور على يوتيوب)</li>
  <li><b>المدة:</b> 34.64 ثانية، 1080×1920، صوت وصورة</li>
  <li><b>الملف:</b> <code>release-crash-1080x1920.mp4</code></li>
</ul>

<h2>الوصف</h2>

<p>نفس الكود بيشتغل في الـ debug وبيكراش في الـ release بـ <code>FATAL EXCEPTION: main</code>، والسبب إن R8 بيشيل الكود اللي مش مستخدم ويصغّر أسماء الكلاسات: <code>UserRepository</code> بقت <code>a</code>، و<code>ProfileViewModel</code> بقت <code>b</code>، و<code>ApiClient</code> بقت <code>c</code> — فأي حاجة بتدور على الكلاس بالاسم بتقع. والفيديو بيوري الحل: تجرب تبني release على موبايل حقيقي، وتحط keep rules زي <code>keep class com.app.model.** { *; }</code>، مع <code>isMinifyEnabled</code> و<code>isShrinkResources</code> في <code>build.gradle.kts</code> (والحجم بينزل من 8 ميجا لـ 5).</p>

<h2>نص الكابشن</h2>

<p>R8 بيصغّر الأسماء في الـ release… وأي كود بيدور بالاسم بيكراش</p>

</div>
