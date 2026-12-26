package com.melendez.caelum.ui.screens.about

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.melendez.caelum.R
import com.melendez.caelum.svg.DynamicColorImageVectors
import com.melendez.caelum.svg.drawablevectors.coder
import com.melendez.caelum.ui.components.CreditItem
import com.melendez.caelum.ui.components.LocalScreenType
import com.melendez.caelum.ui.components.SharedTopBar
import com.melendez.caelum.ui.navigation.Navigator
import com.melendez.caelum.ui.screens.Screens

data class Dependency(
    val title: String,
    val license: String,
    val url: String
)

const val Apache = "Apache License 2.0"

@Composable
fun Credits(navigator: Navigator) {

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val screenType = LocalScreenType.current

    Column {
        SharedTopBar(
            title = stringResource(R.string.credits),
            screenType = screenType,
            navController = navigator,
            scrollBehavior = scrollBehavior
        )
        Credits_Content(modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection))
    }
}

@Preview(device = "id:pixel_9_pro")
@Composable
private fun Credits_Content(modifier: Modifier = Modifier) {
    val context = LocalContext.current

    // List of all dependencies, grouped by category
    val dependencies = listOf(
        // AndroidX dependencies
        Dependency("AndroidX Core", Apache, "https://github.com/androidx/androidx"),
        Dependency("Biometric", Apache, "https://github.com/androidx/androidx"),
        Dependency("Coil Compose", Apache, "https://github.com/coil-kt/coil"),
        Dependency("Credentials", Apache, "https://github.com/androidx/androidx"),
        Dependency(
            "Material Icons Extended",
            Apache,
            "https://mvnrepository.com/artifact/androidx.compose.material/material-icons-extended"
        ),
        Dependency(
            "Navigation 3",
            Apache,
            "https://github.com/androidx/androidx"
        ),
        Dependency("Security Crypto", Apache, "https://github.com/androidx/androidx"),

        // Firebase
        Dependency(
            "Firebase BOM",
            Apache,
            "https://github.com/firebase/firebase-android-sdk"
        ),
        Dependency(
            "Firebase Auth",
            Apache,
            "https://github.com/firebase/firebase-android-sdk"
        ),
        Dependency(
            "Google Play Services Auth",
            Apache,
            "https://github.com/google/google-api-java-client"
        ),
        Dependency(
            "Firebase Messaging",
            Apache,
            "https://github.com/firebase/firebase-android-sdk"
        ),
        Dependency(
            "Firebase App Check",
            Apache,
            "https://github.com/firebase/firebase-android-sdk"
        ),
        Dependency(
            "Google ID",
            Apache,
            "https://developer.android.com/identity/sign-in/credential-manager-siwg"
        ),

        // Lifecycle
        Dependency("Activity KTX", Apache, "https://github.com/androidx/androidx"),
        Dependency(
            "Activity Compose",
            Apache,
            "https://github.com/androidx/androidx"
        ),
        Dependency(
            "Lifecycle ViewModel Compose",
            Apache,
            "https://github.com/androidx/androidx"
        ),
        Dependency(
            "Lifecycle Runtime KTX",
            Apache,
            "https://github.com/androidx/androidx"
        ),
        Dependency(
            "Lifecycle Runtime Compose",
            Apache,
            "https://github.com/androidx/androidx"
        ),
        Dependency(
            "Lifecycle Process",
            Apache,
            "https://github.com/androidx/androidx"
        ),

        // Compose
        Dependency("Compose UI", Apache, "https://github.com/androidx/androidx"),
        Dependency(
            "Compose Animation",
            Apache,
            "https://github.com/androidx/androidx"
        ),
        Dependency(
            "Compose UI Graphics",
            Apache,
            "https://github.com/androidx/androidx"
        ),
        Dependency(
            "Compose UI Tooling Preview",
            Apache,
            "https://github.com/androidx/androidx"
        ),

        // Room
        Dependency("Room Runtime", Apache, "https://github.com/androidx/androidx"),
        Dependency("Room KTX", Apache, "https://github.com/androidx/androidx"),

        // Material
        Dependency(
            "Material 3",
            Apache,
            "https://github.com/material-components/material-components-android"
        ),
        Dependency(
            "Material 3 Window Size Class",
            Apache,
            "https://github.com/androidx/androidx"
        ),
        Dependency(
            "Material Components",
            Apache,
            "https://github.com/material-components/material-components-android"
        ),
        Dependency(
            "Material Color Utilities (bundled HCT)",
            Apache,
            "https://github.com/material-foundation/material-color-utilities"
        ),

        // Third-party
        Dependency("OkHttp", Apache, "https://github.com/square/okhttp"),
        Dependency(
            "kotlinx.serialization",
            Apache,
            "https://github.com/Kotlin/kotlinx.serialization"
        ),
        Dependency(
            "Vico",
            Apache,
            "https://github.com/patrykandpatrick/vico"
        ),
        Dependency(
            "Multiplatform Markdown Renderer",
            Apache,
            "https://github.com/mikepenz/multiplatform-markdown-renderer"
        ),

        // Accompanist, forked into ui/components/PagerIndicator.kt
        Dependency(
            "Accompanist Pager Indicators (forked)",
            Apache,
            "https://github.com/google/accompanist"
        )
    )

    LazyColumn(modifier = modifier) {
        item {
            Surface(
                modifier = Modifier
                    .fillParentMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp)
                    .clip(MaterialTheme.shapes.large)
                    .clearAndSetSemantics {},
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                val painter =
                    rememberVectorPainter(image = DynamicColorImageVectors.coder())
                Image(
                    painter = painter,
                    contentDescription = stringResource(R.string.credits),
                    modifier = Modifier.padding(horizontal = 72.dp, vertical = 48.dp)
                )
            }

        }
        items(dependencies) { (val title, val license, val url) ->
            CreditItem(
                title = title,
                license = license
            ) {
                openUrl(url, context)
            }
        }
    }
}

@Preview(device = "id:pixel_9_pro")
@Composable
private fun Credits_Preview() {
    val navigationState = remember {
        com.melendez.caelum.ui.navigation.NavigationState(
            startRoute = Screens.Main,
            topLevelRoute = mutableStateOf(Screens.Main),
            backStacks = emptyMap()
        )
    }
    Credits(navigator = Navigator(navigationState))
}
