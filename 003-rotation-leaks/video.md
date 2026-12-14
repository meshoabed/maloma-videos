<div dir="rtl" align="right">

<h1>003 · ليه تطبيقك بياكل رام كل ما تلف الموبايل؟</h1>

<ul>
  <li><b>العنوان:</b> ليه تطبيقك بياكل رام كل ما تلف الموبايل؟</li>
  <li><b>التاريخ:</b> 2026-12-14</li>
  <li><b>الحالة:</b> جاهز (مش منشور على يوتيوب)</li>
  <li><b>المدة:</b> 38 ثانية، 1080×1920، صوت وصورة</li>
  <li><b>الملف:</b> <code>rotation-leaks-1080x1920.mp4</code></li>
</ul>

<h2>الوصف</h2>

<p>كل لفة للموبايل بتعمل <code>MainActivity</code> جديدة، والقديمة بتفضل في الذاكرة: في الفيديو ثلاث نسخ ماسكة الرام. وبعدها الأسباب الثلاثة: <code>Handler.postDelayed</code> اللي ماسك النشاط، و<code>Listener</code> مسجل ومش بيتشال، و<code>Singleton</code> ماسك <code>context = this</code>. والحل في الآخر: <code>applicationContext</code> بدل النشاط، وشيل الـ callbacks في <code>onDestroy</code>، مع صورة من LeakCanary ماسكة التسريب.</p>

<h2>نص الكابشن</h2>

<p>كل لفة موبايل = MainActivity جديدة ماسكة في الذاكرة</p>

</div>
