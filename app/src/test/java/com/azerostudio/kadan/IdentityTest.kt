package com.azerostudio.kadan

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.azerostudio.kadan.ecosystem.applyCookies
import com.azerostudio.kadan.ecosystem.expireCookies
import com.azerostudio.kadan.ui.IdentityPanel
import com.azerostudio.kadan.ui.theme.KadanTheme
import com.github.takahirom.roborazzi.captureRoboImage
import java.io.File
import org.json.JSONObject
import org.junit.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34],qualifiers="w360dp-h760dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class IdentityTest {
    @get:Rule val compose=createComposeRule()
    @Test fun cookiesAreScopedAndRemoved() {
        val jar=JSONObject()
        applyCookies(jar,listOf("other=sample","__Host-kadan-pending=a%40example.test; Secure; HttpOnly","__Host-kadan-access=x\ry"))
        check(jar.length()==2 && jar.has("__Host-kadan-pending"))
        applyCookies(jar,listOf("__Host-kadan-pending=; Max-Age=0"))
        check(jar.length()==0)
        applyCookies(jar,listOf("__Host-kadan-pending=a%40example.test; Max-Age=600","__Host-kadan-refresh=stored; Max-Age=5000000"),0)
        check(!expireCookies(jar,599999))
        check(expireCookies(jar,600000) && !jar.has("__Host-kadan-pending"))
        check(jar.has("__Host-kadan-refresh"))
        check(expireCookies(jar,2592000000L) && jar.length()==0)
    }
    private fun screen(name:String){
        val out=File(System.getProperty("kadan.screenshots.dir")?:"build/screenshots")
        out.mkdirs()
        compose.onRoot().captureRoboImage(File(out,"identity-$name.png"))
    }
    @Test fun entryIsOptionalAndValidatesSyntax(){
        compose.setContent { KadanTheme(darkTheme=true){Surface(Modifier.fillMaxSize()){IdentityPanel(restore=false)}} }
        compose.onNodeWithText("Masuk · Kirim kode").assertIsNotEnabled()
        screen("signin")
        compose.onNodeWithText("Buat akun").performClick()
        compose.onNodeWithText("Buat akun · Kirim kode").assertIsNotEnabled()
        screen("signup")
        compose.onNode(hasSetTextAction()).performTextInput("test@custom.example")
        compose.onNodeWithText("Buat akun · Kirim kode").assertIsEnabled()
    }
    @Test fun editRequiresDetails(){
        compose.setContent { KadanTheme(darkTheme=true,monochrome=true){Surface(Modifier.fillMaxSize()){IdentityPanel("edit",restore=false)}} }
        compose.onNodeWithText("Simpan profil").assertIsNotEnabled()
        screen("edit-empty")
    }
    @Test fun verifyRequiresCode(){
        compose.setContent { KadanTheme(darkTheme=false){Surface(Modifier.fillMaxSize()){IdentityPanel("verify",restore=false)}} }
        compose.onNodeWithText("Verifikasi").assertIsNotEnabled()
        screen("otp-empty")
    }
}
