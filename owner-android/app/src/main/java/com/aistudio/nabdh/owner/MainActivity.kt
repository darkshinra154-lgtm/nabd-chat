package com.aistudio.nabdh.owner

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MaterialTheme {
                    OwnerDashboardScreen()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OwnerDashboardScreen() {
    var aiEnabled by remember { mutableStateOf(true) }
    val modules = listOf(
        Triple("المستخدمون والأمان", "عرض الحسابات، تعليق المخالفين، وإدارة الأدوار", Icons.Rounded.AdminPanelSettings),
        Triple("المجموعات والمجتمعات", "مراجعة المجموعات العامة وروابط الدعوة", Icons.Rounded.Groups),
        Triple("توثيق القنوات", "منح أو سحب شارة التوثيق الرسمية", Icons.Rounded.Verified),
        Triple("إدارة البلاغات", "فرز البلاغات المفتوحة وحلها أو تصعيدها", Icons.Rounded.Flag),
        Triple("سجل التدقيق (Audit Log)", "تتبع كل قرار إداري مع الطابع الزمني والفاعل", Icons.Rounded.History)
    )

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("لوحة مالك نبض (Nabdh Owner)") })
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("الربط بالخادم المستقل", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "يتصل هذا التطبيق بعقود OpenAPI في server/shared/api-contracts/openapi.yaml (${BuildConfig.API_BASE_URL}). " +
                                "يتطلب نشر خادم Node.js وقاعدة PostgreSQL لتفعيل الإجراءات الحية.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                            Column {
                                Text("حالة مساعد الذكاء الاصطناعي", style = MaterialTheme.typography.titleSmall)
                                Text(if (aiEnabled) "مفعّل" else "موقوف مؤقتاً", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Switch(checked = aiEnabled, onCheckedChange = { aiEnabled = it })
                    }
                }
            }
            items(modules) { (title, subtitle, icon) ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(icon, contentDescription = title)
                        Column {
                            Text(title, style = MaterialTheme.typography.titleMedium)
                            Text(subtitle, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}
