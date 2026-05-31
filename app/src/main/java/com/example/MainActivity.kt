package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Flashcard
import com.example.ui.FlashcardViewModel
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
  private val viewModel: FlashcardViewModel by viewModels {
    FlashcardViewModel.Factory(application)
  }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      MyApplicationTheme {
        Scaffold(
          modifier = Modifier
            .fillMaxSize()
            .testTag("main_scaffold"),
          topBar = {
            FlashcardTopAppBar(
              onResetDefaults = { viewModel.resetToDefaults() }
            )
          }
        ) { innerPadding ->
          FlashcardScreen(
            viewModel = viewModel,
            modifier = Modifier.padding(innerPadding)
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlashcardTopAppBar(
  onResetDefaults: () -> Unit,
  modifier: Modifier = Modifier
) {
  CenterAlignedTopAppBar(
    title = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
      ) {
        Icon(
          imageVector = Icons.Default.Star,
          contentDescription = "Flashcard Icon",
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "StudyCard Pro",
          fontWeight = FontWeight.Bold,
          style = MaterialTheme.typography.titleLarge
        )
      }
    },
    actions = {
      IconButton(
        onClick = onResetDefaults,
        modifier = Modifier.testTag("reset_defaults_button")
      ) {
        Icon(
          imageVector = Icons.Default.Refresh,
          contentDescription = "Reset default flashcards",
          tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
    },
    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
      containerColor = MaterialTheme.colorScheme.surface
    ),
    modifier = modifier
  )
}

@Composable
fun FlashcardScreen(
  viewModel: FlashcardViewModel,
  modifier: Modifier = Modifier
) {
  val flashcards by viewModel.flashcards.collectAsStateWithLifecycle()
  val currentIndex by viewModel.currentIndex.collectAsStateWithLifecycle()
  val isAnswerRevealed by viewModel.isAnswerRevealed.collectAsStateWithLifecycle()

  var showAddDialog by remember { mutableStateOf(false) }
  var cardToEdit by remember { mutableStateOf<Flashcard?>(null) }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 16.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      if (flashcards.isEmpty()) {
        EmptyState(onAddFirstCard = { showAddDialog = true })
      } else {
        // Clamp index to guard list size changes
        val safeIndex = if (currentIndex >= flashcards.size) 0 else currentIndex
        val currentCard = flashcards[safeIndex]

        Spacer(modifier = Modifier.height(16.dp))

        // Card Counter and ProgressBar
        CardProgressHeader(
          currentIndex = safeIndex,
          totalCards = flashcards.size
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Main Study Flashcard with beautiful flip/reveal interaction
        StudyCard(
          flashcard = currentCard,
          isAnswerRevealed = isAnswerRevealed,
          onFlip = { viewModel.toggleAnswerRevealed() },
          modifier = Modifier.weight(1f)
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Navigation Actions
        NavigationControls(
          onPrevious = { viewModel.previousCard() },
          onNext = { viewModel.nextCard() },
          onFlip = { viewModel.toggleAnswerRevealed() },
          isAnswerRevealed = isAnswerRevealed
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Customization Deck list section
        DeckManagementHeader(
          onAddCardClick = { showAddDialog = true }
        )

        Spacer(modifier = Modifier.height(8.dp))

        // List of all flashcards in current deck
        LazyColumn(
          modifier = Modifier
            .fillMaxWidth()
            .weight(1.2f),
          contentPadding = PaddingValues(bottom = 24.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          items(flashcards, key = { it.id }) { card ->
            val isActive = flashcards.indexOfFirst { it.id == card.id } == safeIndex
            FlashcardRowItem(
              flashcard = card,
              isActive = isActive,
              onEdit = { cardToEdit = card },
              onDelete = { viewModel.deleteFlashcard(card) }
            )
          }
        }
      }
    }

    // Add dialog
    if (showAddDialog) {
      AddEditFlashcardDialog(
        title = "Create Flashcard",
        initialQuestion = "",
        initialAnswer = "",
        onConfirm = { q, a ->
          viewModel.addFlashcard(q, a)
          showAddDialog = false
        },
        onDismiss = { showAddDialog = false }
      )
    }

    // Edit dialog
    cardToEdit?.let { card ->
      AddEditFlashcardDialog(
        title = "Edit Flashcard",
        initialQuestion = card.question,
        initialAnswer = card.answer,
        onConfirm = { q, a ->
          viewModel.updateFlashcard(card, q, a)
          cardToEdit = null
        },
        onDismiss = { cardToEdit = null }
      )
    }
  }
}

@Composable
fun CardProgressHeader(
  currentIndex: Int,
  totalCards: Int,
  modifier: Modifier = Modifier
) {
  val progress = (currentIndex + 1).toFloat() / totalCards
  val animatedProgress by animateFloatAsState(
    targetValue = progress,
    animationSpec = spring(stiffness = Spring.StiffnessLow),
    label = "progress"
  )

  Column(
    modifier = modifier.fillMaxWidth(),
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically
    ) {
      Text(
        text = "STUDY SESSION",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
        letterSpacing = 2.sp
      )
      Text(
        text = "Card ${currentIndex + 1} of $totalCards",
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onBackground
      )
    }
    Spacer(modifier = Modifier.height(8.dp))
    LinearProgressIndicator(
      progress = { animatedProgress },
      modifier = Modifier
        .fillMaxWidth()
        .height(6.dp)
        .clip(RoundedCornerShape(3.dp)),
      color = MaterialTheme.colorScheme.primary,
      trackColor = MaterialTheme.colorScheme.surfaceVariant
    )
  }
}

@Composable
fun StudyCard(
  flashcard: Flashcard,
  isAnswerRevealed: Boolean,
  onFlip: () -> Unit,
  modifier: Modifier = Modifier
) {
  // We use scale & offset transitions for premium tactile feedback
  val cardScale by animateFloatAsState(
    targetValue = if (isAnswerRevealed) 1.02f else 1f,
    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
    label = "scale"
  )

  ElevatedCard(
    modifier = modifier
      .fillMaxWidth()
      .padding(vertical = 8.dp)
      .graphicsLayer {
        scaleX = cardScale
        scaleY = cardScale
      }
      .clickable(
        onClick = onFlip,
        indication = null, // Custom visual ripple already generated by background design
        interactionSource = remember { MutableInteractionSource() }
      )
      .testTag("study_flashcard_container"),
    shape = RoundedCornerShape(24.dp),
    elevation = CardDefaults.elevatedCardElevation(defaultElevation = 6.dp)
  ) {
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          brush = if (!isAnswerRevealed) {
            Brush.verticalGradient(
              colors = listOf(
                MaterialTheme.colorScheme.primaryContainer,
                MaterialTheme.colorScheme.secondaryContainer
              )
            )
          } else {
            Brush.verticalGradient(
              colors = listOf(
                MaterialTheme.colorScheme.tertiaryContainer,
                MaterialTheme.colorScheme.surfaceVariant
              )
            )
          }
        )
        .padding(24.dp)
    ) {
      Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
        // Tag Indicator on top of card
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(
              if (!isAnswerRevealed) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
              } else {
                MaterialTheme.colorScheme.tertiary.copy(alpha = 0.15f)
              }
            )
            .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
          Text(
            text = if (!isAnswerRevealed) "QUESTION" else "ANSWER",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (!isAnswerRevealed) {
              MaterialTheme.colorScheme.primary
            } else {
              MaterialTheme.colorScheme.tertiary
            },
            letterSpacing = 1.sp
          )
        }

        // Question/Answer body
        Box(
          modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .padding(vertical = 16.dp),
          contentAlignment = Alignment.Center
        ) {
          AnimatedContent(
            targetState = isAnswerRevealed,
            transitionSpec = {
              fadeIn(animationSpec = twistTwinSpec(250)) togetherWith
                fadeOut(animationSpec = twistTwinSpec(200))
            },
            label = "text_fade"
          ) { targetRevealed ->
            Text(
              text = if (!targetRevealed) flashcard.question else flashcard.answer,
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
              textAlign = TextAlign.Center,
              modifier = Modifier
                .padding(horizontal = 12.dp)
                .testTag(if (!targetRevealed) "flashcard_question" else "flashcard_answer"),
              color = MaterialTheme.colorScheme.onSurface
            )
          }
        }

        // Action Hints
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center,
          modifier = Modifier
            .fillMaxWidth()
            .alpha(0.7f)
        ) {
          Icon(
            imageVector = Icons.Default.Refresh,
            contentDescription = "Flip Icon",
            modifier = Modifier.size(16.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = if (!isAnswerRevealed) "Tap card to show answer" else "Tap card to show question",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
        }
      }
    }
  }
}

private fun <T> twistTwinSpec(duration: Int): TweenSpec<T> {
  return tween(durationMillis = duration, easing = FastOutSlowInEasing)
}

@Composable
fun NavigationControls(
  onPrevious: () -> Unit,
  onNext: () -> Unit,
  onFlip: () -> Unit,
  isAnswerRevealed: Boolean,
  modifier: Modifier = Modifier
) {
  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceEvenly,
    verticalAlignment = Alignment.CenterVertically
  ) {
    FilledTonalIconButton(
      onClick = onPrevious,
      modifier = Modifier
        .size(54.dp)
        .testTag("previous_button"),
      shape = RoundedCornerShape(16.dp),
      colors = IconButtonDefaults.filledTonalIconButtonColors(
        containerColor = MaterialTheme.colorScheme.primaryContainer
      )
    ) {
      Icon(
        imageVector = Icons.Default.ArrowBack,
        contentDescription = "Previous Card",
        modifier = Modifier.size(24.dp),
        tint = MaterialTheme.colorScheme.onPrimaryContainer
      )
    }

    Button(
      onClick = onFlip,
      modifier = Modifier
        .height(54.dp)
        .weight(1f)
        .padding(horizontal = 16.dp)
        .testTag("show_answer_button"),
      shape = RoundedCornerShape(16.dp),
      colors = ButtonDefaults.buttonColors(
        containerColor = if (isAnswerRevealed) {
          MaterialTheme.colorScheme.secondary
        } else {
          MaterialTheme.colorScheme.primary
        }
      )
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
      ) {
        Icon(
          imageVector = Icons.Default.Check,
          contentDescription = "Visibility icon",
          modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = if (isAnswerRevealed) "Show Question" else "Show Answer",
          fontWeight = FontWeight.Bold,
          style = MaterialTheme.typography.bodyLarge
        )
      }
    }

    FilledTonalIconButton(
      onClick = onNext,
      modifier = Modifier
        .size(54.dp)
        .testTag("next_button"),
      shape = RoundedCornerShape(16.dp),
      colors = IconButtonDefaults.filledTonalIconButtonColors(
        containerColor = MaterialTheme.colorScheme.primaryContainer
      )
    ) {
      Icon(
        imageVector = Icons.Default.ArrowForward,
        contentDescription = "Next Card",
        modifier = Modifier.size(24.dp),
        tint = MaterialTheme.colorScheme.onPrimaryContainer
      )
    }
  }
}

@Composable
fun DeckManagementHeader(
  onAddCardClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Row(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Icon(
        imageVector = Icons.Default.Settings,
        contentDescription = "Settings Icon",
        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
        modifier = Modifier.size(20.dp)
      )
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = "Deck Customize",
        fontWeight = FontWeight.Bold,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground
      )
    }

    Button(
      onClick = onAddCardClick,
      modifier = Modifier.testTag("add_flashcard_button"),
      shape = RoundedCornerShape(12.dp),
      contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
      colors = ButtonDefaults.buttonColors(
        containerColor = MaterialTheme.colorScheme.primary
      )
    ) {
      Icon(
        imageVector = Icons.Default.Add,
        contentDescription = "Add card",
        modifier = Modifier.size(18.dp)
      )
      Spacer(modifier = Modifier.width(4.dp))
      Text(
        text = "Add Card",
        fontWeight = FontWeight.Bold,
        style = MaterialTheme.typography.labelLarge
      )
    }
  }
}

@Composable
fun FlashcardRowItem(
  flashcard: Flashcard,
  isActive: Boolean,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
  modifier: Modifier = Modifier
) {
  OutlinedCard(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    border = BorderStroke(
      width = if (isActive) 2.dp else 1.dp,
      color = if (isActive) {
        MaterialTheme.colorScheme.primary
      } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
      }
    ),
    colors = CardDefaults.outlinedCardColors(
      containerColor = if (isActive) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.12f)
      } else {
        MaterialTheme.colorScheme.surface
      }
    )
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween
    ) {
      Column(
        modifier = Modifier.weight(1f)
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          if (isActive) {
            Box(
              modifier = Modifier
                .size(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(MaterialTheme.colorScheme.primary)
            )
            Spacer(modifier = Modifier.width(6.dp))
          }
          Text(
            text = flashcard.question,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = MaterialTheme.colorScheme.onSurface
          )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = "A: ${flashcard.answer}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
      ) {
        IconButton(
          onClick = onEdit,
          modifier = Modifier
            .size(36.dp)
            .testTag("edit_card_button_${flashcard.id}")
        ) {
          Icon(
            imageVector = Icons.Default.Edit,
            contentDescription = "Edit Card",
            modifier = Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.primary
          )
        }

        IconButton(
          onClick = onDelete,
          modifier = Modifier
            .size(36.dp)
            .testTag("delete_card_button_${flashcard.id}")
        ) {
          Icon(
            imageVector = Icons.Default.Delete,
            contentDescription = "Delete Card",
            modifier = Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.error
          )
        }
      }
    }
  }
}

@Composable
fun EmptyState(
  onAddFirstCard: () -> Unit,
  modifier: Modifier = Modifier
) {
  Column(
    modifier = modifier
      .fillMaxSize()
      .padding(24.dp),
    verticalArrangement = Arrangement.Center,
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    Card(
      shape = RoundedCornerShape(24.dp),
      colors = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
      ),
      modifier = Modifier.padding(24.dp)
    ) {
      Column(
        modifier = Modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
      ) {
        Icon(
          imageVector = Icons.Default.Warning,
          contentDescription = "Empty Deck Icon",
          modifier = Modifier.size(64.dp),
          tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
          text = "Your Deck Is Empty",
          fontWeight = FontWeight.Bold,
          style = MaterialTheme.typography.titleMedium,
          textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
          text = "Start customizing your study list by adding custom cards below.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(
          onClick = onAddFirstCard,
          shape = RoundedCornerShape(12.dp)
        ) {
          Icon(
            imageVector = Icons.Default.Add,
            contentDescription = "Add Icon"
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text("Add First Card")
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditFlashcardDialog(
  title: String,
  initialQuestion: String,
  initialAnswer: String,
  onConfirm: (question: String, answer: String) -> Unit,
  onDismiss: () -> Unit
) {
  var questionText by remember { mutableStateOf(initialQuestion) }
  var answerText by remember { mutableStateOf(initialAnswer) }

  var questionError by remember { mutableStateOf(false) }
  var answerError by remember { mutableStateOf(false) }

  Dialog(onDismissRequest = onDismiss) {
    Card(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp)
        .testTag("add_edit_dialog"),
      shape = RoundedCornerShape(24.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(24.dp),
        horizontalAlignment = Alignment.Start
      ) {
        Text(
          text = title,
          fontWeight = FontWeight.Bold,
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(20.dp))

        // Question Input
        Text(
          text = "Question Front",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        OutlinedTextField(
          value = questionText,
          onValueChange = {
            questionText = it
            questionError = false
          },
          placeholder = { Text("Enter prompt or question...") },
          modifier = Modifier
            .fillMaxWidth()
            .testTag("dialog_question_input"),
          shape = RoundedCornerShape(12.dp),
          isError = questionError,
          singleLine = false,
          maxLines = 3
        )
        if (questionError) {
          Text(
            text = "Question cannot be blank",
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(start = 4.dp, top = 2.dp)
          )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Answer Input
        Text(
          text = "Answer Back",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        OutlinedTextField(
          value = answerText,
          onValueChange = {
            answerText = it
            answerError = false
          },
          placeholder = { Text("Enter response or definition...") },
          modifier = Modifier
            .fillMaxWidth()
            .testTag("dialog_answer_input"),
          shape = RoundedCornerShape(12.dp),
          isError = answerError,
          singleLine = false,
          maxLines = 3
        )
        if (answerError) {
          Text(
            text = "Answer cannot be blank",
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(start = 4.dp, top = 2.dp)
          )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Action Row
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End
        ) {
          TextButton(
            onClick = onDismiss,
            modifier = Modifier.testTag("dialog_cancel_button")
          ) {
            Text("Cancel", fontWeight = FontWeight.SemiBold)
          }
          Spacer(modifier = Modifier.width(8.dp))
          Button(
            onClick = {
              val isQBlank = questionText.isBlank()
              val isABlank = answerText.isBlank()
              if (isQBlank) questionError = true
              if (isABlank) answerError = true

              if (!isQBlank && !isABlank) {
                onConfirm(questionText, answerText)
              }
            },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.testTag("dialog_save_button")
          ) {
            Text("Save", fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  }
}
