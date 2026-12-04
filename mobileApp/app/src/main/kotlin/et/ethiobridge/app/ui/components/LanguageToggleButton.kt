package et.ethiobridge.app.ui.components

import android.app.Activity
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import et.ethiobridge.app.ui.theme.DeepCharcoal
import et.ethiobridge.app.ui.theme.SurfaceWhite
import et.ethiobridge.app.util.LocaleManager

@Composable
fun LanguageToggleButton(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val currentLang by LocaleManager.currentLanguage.collectAsState()
    val label = if (currentLang == "am") "English" else "አማርኛ"

    Surface(
        color = SurfaceWhite,
        shape = RoundedCornerShape(20.dp),
        modifier = modifier
            .border(1.dp, DeepCharcoal.copy(alpha = 0.25f), RoundedCornerShape(20.dp))
            .clickable {
                (context as? Activity)?.let { LocaleManager.toggleLanguage(it) }
            }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Language,
                contentDescription = "Switch Language",
                tint = DeepCharcoal,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                color = DeepCharcoal,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
