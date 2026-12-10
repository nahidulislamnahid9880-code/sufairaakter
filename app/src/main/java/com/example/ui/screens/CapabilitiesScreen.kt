package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SettingsApplications
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ChampagneGold
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.MidnightBg
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SapphireBlue
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletPrimary

private data class CapabilityGroup(
    val titleBn: String,
    val descriptionBn: String,
    val icon: ImageVector,
    val examples: List<String>,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CapabilitiesScreen(
    onNavigateBack: () -> Unit,
    onSelectPrompt: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val groups = listOf(
        CapabilityGroup(
            titleBn = "অ্যাপস ও সেটিংস চালু করা",
            descriptionBn = "আপনার ফোনে ইনস্টল করা অ্যাপ ও সিস্টেম সেটিংস খুলুন",
            icon = Icons.Filled.Apps,
            examples = listOf("ইউটিউব খোলো", "হোয়াটসঅ্যাপ ওপেন করো", "ফেসবুক চালু করো", "ব্লুটুথ সেটিংস খোলো"),
        ),
        CapabilityGroup(
            titleBn = "কল ও মেসেজ প্রস্তুতি (অনুমতিসহ)",
            descriptionBn = "নম্বর ডায়ালারে বসানো বা এসএমএস ড্রাফট তৈরি (প্রতিবার আপনার নিশ্চিতকরণ নেবে)",
            icon = Icons.Filled.Call,
            examples = listOf("০১৭১১০০০০০০ নম্বরে কল করার জন্য ডায়ালার খোলো", "০১৮১১০০০০০০ নম্বরে 'আমি একটু পরে ফোন করছি' মেসেজ লেখো"),
        ),
        CapabilityGroup(
            titleBn = "অ্যালার্ম, টাইমার ও রিমাইন্ডার",
            descriptionBn = "দৈনন্দিন কাজের সময়সূচি ও অ্যালার্ম সেট করুন",
            icon = Icons.Filled.Alarm,
            examples = listOf("সকাল ৬টা ৩০ মিনিটে অ্যালার্ম দাও", "১০ মিনিটের টাইমার সেট করো", "বিকেল ৫টায় মিটিং রিমাইন্ডার যোগ করো"),
        ),
        CapabilityGroup(
            titleBn = "সময় ও তারিখ জানা",
            descriptionBn = "তাৎক্ষণিক বাংলায় বর্তমান তারিখ ও সময় শুনুন",
            icon = Icons.Filled.Schedule,
            examples = listOf("আজকের তারিখ কী?", "এখন কয়টা বাজে?"),
        ),
        CapabilityGroup(
            titleBn = "ইন্টারনেট সার্চ ও ওয়েবসাইট",
            descriptionBn = "যেকোনো তথ্য খুঁজুন বা নিরাপদ ওয়েবসাইট খুলুন",
            icon = Icons.Filled.Search,
            examples = listOf("ঢাকার আজকের আবহাওয়া সার্চ করো", "wikipedia.org ওয়েবসাইট খোলো"),
        ),
        CapabilityGroup(
            titleBn = "সমর্থিত ডিভাইস নিয়ন্ত্রণ",
            descriptionBn = "অ্যান্ড্রয়েডের অনুমোদিত ভলিউম, ফ্ল্যাশলাইট ও সেটিংস প্যানেল",
            icon = Icons.Filled.SettingsApplications,
            examples = listOf("মিডিয়া ভলিউম বাড়াও", "ফ্ল্যাশলাইট চালু করো", "ওয়াই-ফাই প্যানেল খোলো"),
        ),
    )

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = ObsidianBg,
        topBar = {
            TopAppBar(
                title = { Text("সুফাইরা যা করতে পারে", color = TextPrimary) },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("capabilities_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "ফিরে যান",
                            tint = TextPrimary,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MidnightBg),
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "যেকোনো উদাহরণে ট্যাপ করলে কমান্ডটি সরাসরি সুফাইরার কাছে পাঠানো হবে।",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )

                groups.forEach { group ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
                        border = BorderStroke(1.dp, GlassBorder),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(group.icon, contentDescription = null, tint = ChampagneGold, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(group.titleBn, style = MaterialTheme.typography.titleMedium, color = ChampagneGold)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(group.descriptionBn, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            Spacer(modifier = Modifier.height(10.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                group.examples.forEach { prompt ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = SurfaceElevated,
                                        border = BorderStroke(1.dp, VioletPrimary.copy(alpha = 0.3f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onSelectPrompt(prompt) },
                                    ) {
                                        Text(
                                            text = "“$prompt”",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = SapphireBlue,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
