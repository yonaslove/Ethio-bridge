package et.ethiobridge.app.ui.components

import android.app.Activity
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import et.ethiobridge.app.ui.theme.DeepCharcoal
import et.ethiobridge.app.ui.theme.JewelCyan
import et.ethiobridge.app.ui.theme.SurfaceWhite
import et.ethiobridge.app.util.LocaleManager

@Composable
fun LanguageToggleButton(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val currentLangCode by LocaleManager.currentLanguage.collectAsState()
    val currentLang = LocaleManager.getLanguageInfo(currentLangCode)
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        Surface(
            color = SurfaceWhite,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .border(1.dp, DeepCharcoal.copy(alpha = 0.25f), RoundedCornerShape(20.dp))
                .clickable { expanded = true }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Language,
                    contentDescription = "Select Language",
                    tint = DeepCharcoal,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = currentLang.nativeName,
                    color = DeepCharcoal,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = null,
                    tint = DeepCharcoal,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            LocaleManager.supportedLanguages.forEach { lang ->
                val isSelected = lang.code == currentLangCode
                DropdownMenuItem(
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = lang.nativeName,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) JewelCyan else DeepCharcoal
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = JewelCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    },
                    onClick = {
                        expanded = false
                        (context as? Activity)?.let { LocaleManager.setLanguage(it, lang.code) }
                    }
                )
            }
        }
    }
}
