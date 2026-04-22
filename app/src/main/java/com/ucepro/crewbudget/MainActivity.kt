package com.ucepro.crewbudget


import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import com.ucepro.crewbudget.core.navigation.AppNav
import com.ucepro.crewbudget.core.presentation.ui.theme.AppBackground
import com.ucepro.crewbudget.core.presentation.ui.theme.AppRoot
import com.ucepro.crewbudget.core.presentation.ui.theme.InventoryControlTheme

class MainActivity : ComponentActivity() {


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            InventoryControlTheme(dynamicColor = false) {
                AppRoot {
                    AppBackground {
                        Box(
                            Modifier
                                .fillMaxSize()

                        ) {
                            AppNav()
                        }
                    }
                }
            }
        }
    }
}
