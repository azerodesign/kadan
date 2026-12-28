package com.azerostudio.kadan.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.azerostudio.kadan.ui.theme.KadanIcons

/*
 * Kerangka subpage Pengaturan: header ringkas dengan tombol kembali
 * (bukan linear TopAppBar) supaya terasa seperti Settings iOS —
 * judul besar, konten scroll, tanpa nested-scroll di dalam sheet.
 */
@Composable
internal fun SettingsSubpage(
    title: String,
    onBack: () -> Unit,
    subtitle: String? = null,
    content: @Composable () -> Unit
) {
    // Surface wajib: tanpa ini Text tanpa warna eksplisit mewarisi
    // LocalContentColor default (hitam), sehingga judul subpage nyaris
    // tak terbaca di atas charcoal. StreaksScreen memakai pola sama.
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = 24.dp)
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 6.dp, end = 16.dp, top = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Box(
                        Modifier.size(36.dp).clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painterResource(KadanIcons.ArrowLeft.solid),
                            contentDescription = "Kembali",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                Column(Modifier.weight(1f).padding(start = 6.dp)) {
                    Text(
                        title,
                        // Judul subpage dinaikkan dari headlineSmall (17sp)
                        // ke titleLarge 21sp + warna onBackground eksplisit:
                        // versi pertama terlalu kecil dan, tanpa warna
                        // eksplisit, nyaris hitam di atas charcoal.
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontSize = 21.sp,
                            lineHeight = 27.sp
                        ),
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    if (subtitle != null) {
                        Text(
                            subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Spacer(14)
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                content()
            }
        }
    }
}

@Composable
internal fun Spacer(height: Int) {
    Box(Modifier.height(height.dp))
}

/** Padding bawah aman untuk konten sheet yang bisa scroll. */
@Composable
internal fun safeBottomPadding(): PaddingValues =
    WindowInsets.navigationBars.asPaddingValues()
