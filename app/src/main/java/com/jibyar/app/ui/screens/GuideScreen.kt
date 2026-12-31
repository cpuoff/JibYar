package com.jibyar.app.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jibyar.app.ui.components.JibCard
import com.jibyar.app.ui.components.JibHeader
import com.jibyar.app.ui.theme.JibColors

@Composable
fun GuideScreen(onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        JibHeader(title = "راهنما", showBack = true, onBack = onBack)

        Spacer(Modifier.height(10.dp))

        GuideSection(
            title = "جیب‌یار چیست؟",
            body = "یک دفتر خرج شخصی فارسی و راست‌به‌چپ با تقویم شمسی. می‌توانی هزینه، درآمد و پس‌انداز را دستی ثبت کنی " +
                "یا بگذری تراکنش‌های بانکی از روی پیامک‌های بانک‌ها خودکار ثبت شوند. همه‌ی داده‌ها فقط روی گوشی خودت ذخیره می‌شوند " +
                "و برنامه هیچ نیازی به اینترنت ندارد."
        )

        GuideSection(
            title = "ثبت دستی تراکنش",
            body = "در تب «+ ثبت» نوع تراکنش (هزینه / درآمد / پس‌انداز) را انتخاب کن، مبلغ را بنویس، توضیح و تاریخ شمسی را کامل کن " +
                "و دسته را از دایره‌ها انتخاب کن. با «ثبت و ساخت میان‌بر» یک میان‌بر می‌سازی که دفعه‌ی بعد با یک ضربه پر می‌شود.\n\n" +
                "برای حذف یا ویرایش، روی هر ردیف در «آخرین ثبت‌ها» یا «ریز ثبت‌ها» بزن؛ گزینه‌ی «حذف تراکنش» پایین پنجره‌ی جزئیات، " +
                "کم‌رنگ و همراه با تأیید است تا اشتباهی پاک نشود."
        )

        GuideSection(
            title = "بلوک‌های پیامک (ثبت خودکار از پیامک بانک)",
            body = "۱) در «بیشتر ← بلوک‌های پیامک» با «افزودن بلوک» یک بلوک بساز و اسمش را بنویس (مثلاً بانک ملت).\n" +
                "۲) شماره‌ی فرستنده‌ها را دستی وارد کن یا با «انتخاب از پیامک‌های گوشی» از میان فرستنده‌های پیامک‌های اخیر انتخاب کن. " +
                "می‌توانی چند شماره برای یک بانک اضافه کنی؛ «+۹۸»، «۹۸» و صفر ابتدایی خودکار یکسان‌سازی می‌شوند.\n" +
                "۳) واحد پول پیامک را انتخاب کن: اگر پیامک‌ها به «ریال» هستند، جیب‌یار خودکار بر ۱۰ تقسیم می‌کند تا تومان شود.\n" +
                "۴) در تب «نمونه واریز» و «نمونه برداشت»، یک پیامک واقعی از همان بانک را بچسبان.\n" +
                "۵) جیب‌یار همه‌ی عددها، تاریخ و ساعت نمونه را جدا می‌کند و حدس می‌زند کدام «مبلغ»، «مانده حساب»، «تاریخ»، «ساعت» یا «نادیده» است. " +
                "روی هر عدد بزن تا نقشش را عوض کنی. حتماً یک عدد باید «مبلغ» باشد.\n" +
                "۶) الگوی regex خودکار پایین همان بخش ساخته می‌شود (گروه‌های نام‌دار amount، balance، date و time). " +
                "می‌توانی دستی ویرایشش کنی یا با «بازتولید الگو» دوباره بسازی.\n" +
                "۷) در جعبه‌ی «آزمایش زنده» یک پیامک واقعی دیگر بچسبان و ببین مبلغ و مانده درست دربیاید.\n" +
                "۸) بلوک را فعال کن. از این به بعد هر پیامک جدید از آن شماره‌ها در لحظه شناسایی می‌شود، در دیتابیس ثبت " +
                "می‌شود و یک اعلان بالای صفحه می‌آید: «برداشت جدید از بانک ملت: ۲۵۰,۰۰۰ تومان». با زدن روی اعلان، " +
                "جزئیات همان تراکنش باز می‌شود تا سریع دسته‌اش را انتخاب کنی.\n\n" +
                "پیامک‌هایی که قبل از فعال‌کردن بلوک رسیده‌اند با دکمه‌ی «اسکن پیامک‌های اخیر» (۶۰ روز اخیر) پیدا و با جلوگیری از تکرار وارد می‌شوند."
        )

        GuideSection(
            title = "اجازه‌ی پیامک و اعلان (اندروید ۱۳ به بعد)",
            body = "برای خواندن خودکار پیامک‌ها دو اجازه لازم است: «دریافت پیامک» و «خواندن پیامک». برای دیدن اعلان تراکنش‌های جدید هم " +
                "«اجازه‌ی اعلان» لازم است. همه را از صفحه‌ی «بلوک‌های پیامک» می‌توانی بدهی.\n\n" +
                "اگر برنامه را مستقیماً به‌صورت APK نصب کرده‌ای (نه از گوگل‌پلی)، ممکن است اندروید ۱۳+ گزینه‌ی اجازه‌ی پیامک را " +
                "«محدود» کند و دکمه‌ی اجازه کار نکند. راه‌حل: به تنظیمات ← برنامه‌ها ← جیب‌یار برو، از منوی سه‌نقطه‌ی بالای صفحه " +
                "گزینه‌ی «Allow restricted settings / اجازه‌ی تنظیمات محدود» را بزن، بعد دوباره از داخل برنامه اجازه را بده."
        )

        GuideSection(
            title = "سررسیدها و یادآوری",
            body = "در «سررسیدها» قسط‌ها و قبض‌های دوره‌ای را با مبلغ، تاریخ اولین سررسید، تعداد قسط و تعداد روز قبل از سررسید که " +
                "باید یادآوری شود ثبت کن. هر روز ساعت ۹ صبح (و بررسی دوره‌ای هر ۶ ساعت) قسط‌های نزدیک یا عقب‌افتاده یادآوری می‌شوند. " +
                "با «پرداخت شد» یک قسط جلو می‌رود و اگر بخواهی همان مبلغ هم‌زمان به‌عنوان هزینه ثبت می‌شود. " +
                "برای یادآوری دقیق‌تر، اجازه‌ی «آلارم و یادآور» (Alarms & reminders) را در تنظیمات برنامه روشن کن."
        )

        GuideSection(
            title = "بودجه، هدف، دنگ و قرض",
            body = "در «بودجه و هدف» می‌توانی برای هر ماه سقف کل و سقف هر دسته تعیین کنی و هدف پس‌انداز بسازی. " +
                "در «دنگ و قرض» طلب‌ها و بدهی‌هایت را با یک ضربه «تسویه شد» علامت بزن."
        )

        GuideSection(
            title = "پشتیبان و قفل",
            body = "در «پشتیبان» می‌توانی از همه‌ی داده‌ها فایل JSON بگیری، آن را با دیگران/برنامه‌های دلخواه به اشتراک بگذاری یا " +
                "از یک فایل پشتیبان بازیابی کنی. در «قفل» می‌توانی رمز ۴ رقمی بگذاری تا هر بار بازکردن برنامه رمز بخواهد."
        )

        GuideSection(
            title = "حریم خصوصی",
            body = "جیب‌یار هیچ مجوز اینترنتی ندارد؛ نه پیامکی جایی فرستاده می‌شود، نه تراکنشی. همه‌چیز در دیتابیس محلی گوشی " +
                "خودت می‌ماند و با پاک‌کردن برنامه از بین می‌رود — پس قبل از حذف برنامه، پشتیبان بگیر."
        )

        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun GuideSection(title: String, body: String) {
    Spacer(Modifier.height(10.dp))
    JibCard(modifier = Modifier.fillMaxWidth()) {
        Column {
            Text(
                text = title,
                color = JibColors.TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = body,
                color = JibColors.TextSecondary,
                fontSize = 12.sp,
                lineHeight = 21.sp
            )
        }
    }
    Spacer(Modifier.height(4.dp))
}
