package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.KnowledgeLibraryPanel

/**
 * Authenticated entry point for the recovered knowledge library and formative routes.
 *
 * The owner id is always the Google UID resolved by the main shell, so the local practice file is
 * isolated per account. Routes are formative only: they never write EduCoins, official grades or
 * cloud state, and Mochi appears as a teacher without exposing the learner's free text.
 */
@Composable
fun KnowledgeLearningScreen(
    ownerId: String,
    preferredApproach: String?,
    subjectApproaches: Map<String, String>,
    petName: String,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        TextButton(
            onClick = onBack,
            modifier = Modifier.testTag("knowledge_back")
        ) {
            Icon(
                imageVector = Icons.Rounded.ArrowBack,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.size(6.dp))
            Text("Volver a Aprender")
        }

        OutlinedCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("knowledge_mochi_teacher")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Pets,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Mochi docente · $petName",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    "Te acompaña con ejemplos, pistas y rutas de práctica. Puedes avanzar sin prisa: " +
                        "el tiempo que tardes no baja tu resultado."
                )
                Text(
                    text = "Las rutas son formativas y no alteran tus notas oficiales. Las recompensas " +
                        "solo se acreditan con validación, nunca desde este panel.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Text(
            text = "Biblioteca y rutas de conocimiento",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        KnowledgeLibraryPanel(
            ownerId = ownerId,
            preferredApproach = preferredApproach,
            subjectApproaches = subjectApproaches
        )
    }
}
