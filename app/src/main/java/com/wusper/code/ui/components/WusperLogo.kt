package com.wusper.code.ui.components

import androidx.compose.foundation.Image
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.wusper.code.R

@Composable
fun WusperLogoImage(
    modifier: Modifier = Modifier,
    contentDescription: String? = "Wusper Code"
) {
    val isDark = MaterialTheme.colorScheme.background.red < 0.5f
    val resId = if (isDark) R.drawable.wusper_logo_dark else R.drawable.wusper_logo_light
    Image(
        painter = painterResource(id = resId),
        contentDescription = contentDescription,
        contentScale = ContentScale.Fit,
        modifier = modifier
    )
}
