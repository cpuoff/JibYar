package com.jibyar.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import com.jibyar.app.ui.components.JibText as Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.jibyar.app.R
import com.jibyar.app.core.BankLogo
import com.jibyar.app.core.BankLogos
import com.jibyar.app.ui.theme.JibColors

/**
 * دیالوگ مشترک انتخاب دستی لوگوی بانک/سرویس (نسخه‌ی 1.6.1) — در ویرایش بلوک پیامک و
 * فرم قسط/قبض استفاده می‌شود.
 *
 * لیست با [LazyColumn] و ارتفاع محدود (`heightIn(max = ...)`) ساخته می‌شود تا:
 * - هیچ‌وقت `LazyColumn` با ارتفاع بی‌نهایت اندازه‌گیری نشود (خطای رایج دیالوگ‌ها)،
 * - همه‌ی ۳۸ لوگو هم‌زمان روی صحنه ساخته و پارس نشوند.
 */
@Composable
fun BankLogoPickerDialog(
    selectedKey: String?,
    autoLogo: BankLogo?,
    onSelect: (String?) -> Unit,
    onDismiss: () -> Unit,
    title: String = "لوگوی بانک یا سرویس",
    subtitle: String = "پیش‌فرض خودکار از روی نام بلوک و فرستنده تشخیص داده می‌شود؛ می‌توانی دستی هم انتخاب کنی."
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = JibColors.SurfaceHi,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(16.dp)) {
                Text(
                    title,
                    color = JibColors.TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    color = JibColors.TextSecondary,
                    fontSize = 11.sp,
                    lineHeight = 17.sp
                )
                Spacer(Modifier.height(10.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    item(key = "auto") {
                        LogoPickRow(
                            logo = autoLogo,
                            title = "تشخیص خودکار",
                            subtitle = autoLogo?.nameFa ?: "بدون لوگو",
                            selected = BankLogos.byKey(selectedKey) == null,
                            onClick = { onSelect(null) }
                        )
                    }
                    // اگر «تشخیص خودکار» همین حالا این لوگو را نشان می‌دهد، همان لوگو از پایین
                    // لیست فیلتر می‌شود تا دوبار پشت سر هم دیده نشود (فیلتر پویا، بدون حذف دائمی).
                    items(items = BankLogos.pickerList(autoLogo), key = { it.key }) { logo ->
                        LogoPickRow(
                            logo = logo,
                            title = logo.nameFa,
                            subtitle = logo.kind.label,
                            selected = selectedKey?.equals(logo.key, ignoreCase = true) == true,
                            onClick = { onSelect(logo.key) }
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                PillButton(
                    text = "بستن",
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    background = JibColors.Surface,
                    contentColor = JibColors.TextPrimary,
                    borderColor = JibColors.Ring,
                    height = 44.dp,
                    fontSize = 13,
                    bold = false
                )
            }
        }
    }
}

/** ردیف انتخاب لوگو در دیالوگ انتخاب دستی لوگوی بانک */
@Composable
private fun LogoPickRow(
    logo: BankLogo?,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) JibColors.Hero else JibColors.Surface)
            .border(
                1.dp,
                if (selected) JibColors.HeroBorder else JibColors.Ring,
                RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (logo != null) {
            BankLogoBadge(logo = logo, size = 34.dp)
        } else {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(JibColors.SurfaceHi),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_ph_magic_wand),
                    contentDescription = null,
                    tint = JibColors.TextSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                color = if (selected) JibColors.HeroText else JibColors.TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Text(
                text = subtitle,
                color = if (selected) JibColors.HeroTextDim else JibColors.TextSecondary,
                fontSize = 10.sp,
                maxLines = 1
            )
        }
        if (selected) {
            Text("✓", color = JibColors.Income, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        }
    }
}
