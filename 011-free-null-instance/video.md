<div dir="rtl" align="right">

<h1>011 · ليه اللعبة بتقولي Attempt to call function on a null instance؟</h1>

<ul>
  <li><b>العنوان:</b> ليه اللعبة بتقولي Attempt to call function on a null instance؟</li>
  <li><b>التاريخ:</b> 2026-12-14</li>
  <li><b>الحالة:</b> جاهز (مش منشور على يوتيوب)</li>
  <li><b>المدة:</b> 30.64 ثانية، 1080×1920، صوت وصورة</li>
  <li><b>الملف:</b> <code>free-null-instance-1080x1920.mp4</code></li>
</ul>

<h2>الوصف</h2>

<p>بعد <code>enemy.free()</code> الأوبجكت بيتمسح فعلاً، فأي استدعاء بعده بيحصل على null instance. الفيديو بيوري إن المشكلة في كلمة واحدة، وإن الحل إنك تستخدم <code>queue_free()</code> أو تتأكد بـ <code>is_instance_valid()</code> قبل الاستدعاء، وتفضّي المرجع بعد المسح.</p>

<h2>نص الكابشن</h2>

<p>بعد free() المرجع بيبقى null… وكل استدعاء بعده بيقع</p>

</div>
