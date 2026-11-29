package com.swordfish.lemuroid.app.mobile.feature.settings.about

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.swordfish.lemuroid.BuildConfig
import com.swordfish.lemuroid.R
import com.swordfish.lemuroid.app.utils.android.settings.LemuroidCardSettingsGroup
import com.swordfish.lemuroid.app.utils.android.settings.LemuroidSettingsMenuLink
import com.swordfish.lemuroid.app.utils.android.settings.LemuroidSettingsPage

/** Lemuroid-S: version, links, credits and the license of each emulator core. */
@Composable
fun AboutScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    LemuroidSettingsPage(modifier = modifier.fillMaxSize()) {
        LemuroidCardSettingsGroup(title = { Text(text = APP_NAME) }) {
            LemuroidSettingsMenuLink(
                title = { Text(text = stringResource(R.string.about_version, BuildConfig.VERSION_NAME)) },
                subtitle = { Text(text = stringResource(R.string.about_developer, DEVELOPER)) },
                onClick = { context.openUrl("$REPO_URL/releases") },
            )
            LemuroidSettingsMenuLink(
                title = { Text(text = stringResource(R.string.about_source_code)) },
                subtitle = { Text(text = stringResource(R.string.about_source_code_description)) },
                onClick = { context.openUrl(REPO_URL) },
            )
            LemuroidSettingsMenuLink(
                title = { Text(text = stringResource(R.string.about_report_problem)) },
                subtitle = { Text(text = stringResource(R.string.about_report_problem_description)) },
                onClick = { context.openUrl("$REPO_URL/issues") },
            )
        }
        LemuroidCardSettingsGroup(title = { Text(text = stringResource(R.string.about_credits)) }) {
            LemuroidSettingsMenuLink(
                title = { Text(text = "Lemuroid") },
                subtitle = { Text(text = stringResource(R.string.about_credits_lemuroid)) },
                onClick = { context.openUrl("https://github.com/Swordfish90/Lemuroid") },
            )
            LemuroidSettingsMenuLink(
                title = { Text(text = "libretro") },
                subtitle = { Text(text = stringResource(R.string.about_credits_libretro)) },
                onClick = { context.openUrl("https://github.com/libretro") },
            )
        }
        LemuroidCardSettingsGroup(title = { Text(text = stringResource(R.string.about_cores)) }) {
            CORES.forEach { (name, license, repo) ->
                LemuroidSettingsMenuLink(
                    title = { Text(text = name) },
                    subtitle = {
                        Text(text = license ?: stringResource(R.string.about_license_noncommercial))
                    },
                    onClick = { context.openUrl("https://github.com/$repo") },
                )
            }
        }
    }
}

private fun Context.openUrl(url: String) {
    runCatching {
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }.onFailure {
        // No browser (some TVs): show the address instead.
        Toast.makeText(this, url, Toast.LENGTH_LONG).show()
    }
}

private const val APP_NAME = "Lemuroid-S"
private const val DEVELOPER = "DCXZero"
private const val REPO_URL = "https://github.com/DCaedus/Lemuroid-S"

/** Name, license (null: free for non-commercial use only) and GitHub repository of each core. */
private val CORES =
    listOf(
        Triple("a5200", "GPL-2.0", "libretro/a5200"),
        Triple("Azahar", "GPL-2.0", "azahar-emu/azahar"),
        Triple("Beetle Cygne", "GPL-2.0", "libretro/beetle-wswan-libretro"),
        Triple("Beetle NeoPop", "GPL-2.0", "libretro/beetle-ngp-libretro"),
        Triple("Beetle PCE Fast", "GPL-2.0", "libretro/beetle-pce-fast-libretro"),
        Triple("Beetle VB", "GPL-2.0", "libretro/beetle-vb-libretro"),
        Triple("DOSBox Pure", "GPL-2.0", "schellingb/dosbox-pure"),
        Triple("FBNeo", null, "libretro/FBNeo"),
        Triple("FCEUmm", "GPL-2.0", "libretro/libretro-fceumm"),
        Triple("Flycast", "GPL-2.0", "flyinghead/flycast"),
        Triple("FreeIntv", "GPL-3.0", "libretro/FreeIntv"),
        Triple("Gambatte", "GPL-2.0", "libretro/gambatte-libretro"),
        Triple("Gearcoleco", "GPL-3.0", "drhelius/Gearcoleco"),
        Triple("Genesis Plus GX", null, "libretro/Genesis-Plus-GX"),
        Triple("Handy", "Zlib", "libretro/libretro-handy"),
        Triple("MAME 2003-Plus", null, "libretro/mame2003-plus-libretro"),
        Triple("melonDS DS", "GPL-3.0", "JesseTG/melonds-ds"),
        Triple("mGBA", "MPL-2.0", "libretro/mgba"),
        Triple("Mupen64Plus-Next", "GPL-2.0", "libretro/mupen64plus-libretro-nx"),
        Triple("NeoCD", "LGPL-3.0", "libretro/neocd_libretro"),
        Triple("PCSX ReARMed", "GPL-2.0", "libretro/pcsx_rearmed"),
        Triple("PicoDrive", null, "libretro/picodrive"),
        Triple("PokeMini", "GPL-3.0", "libretro/PokeMini"),
        Triple("PPSSPP", "GPL-2.0", "hrydgard/ppsspp"),
        Triple("ProSystem", "GPL-2.0", "libretro/prosystem-libretro"),
        Triple("Snes9x", null, "libretro/snes9x"),
        Triple("Stella", "GPL-2.0", "stella-emu/stella"),
        Triple("vecx", "GPL-3.0", "libretro/libretro-vecx"),
    )
