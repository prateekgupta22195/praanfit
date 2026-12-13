package com.pg.praanfit.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Female
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Male
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

private enum class OnboardingStep { GENDER, WEIGHT }

@Composable
fun OnboardingScreen(viewModel: OnboardingViewModel) {
    var step by rememberSaveable { mutableStateOf(OnboardingStep.GENDER) }
    var selectedGender by rememberSaveable { mutableStateOf("") }
    var weight by rememberSaveable { mutableStateOf("70") }

    BackHandler(enabled = step == OnboardingStep.WEIGHT) { step = OnboardingStep.GENDER }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.FitnessCenter,
            contentDescription = null,
            modifier = Modifier.size(80.dp),
            tint = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "Welcome to PraanFit",
            style = MaterialTheme.typography.headlineLarge,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Your personal fitness companion",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(48.dp))

        when (step) {
            OnboardingStep.GENDER -> GenderSelection(
                selectedGender = selectedGender,
                onGenderSelected = { selectedGender = it },
                onNext = { step = OnboardingStep.WEIGHT }
            )
            OnboardingStep.WEIGHT -> WeightEntry(
                weight = weight,
                onWeightChanged = { weight = it },
                onComplete = {
                    val w = weight.toFloatOrNull() ?: 70f
                    viewModel.completeOnboarding(selectedGender, w)
                }
            )
        }
    }
}

@Composable
private fun GenderSelection(
    selectedGender: String,
    onGenderSelected: (String) -> Unit,
    onNext: () -> Unit
) {
    Text(
        text = "Select your gender",
        style = MaterialTheme.typography.titleLarge
    )

    Spacer(modifier = Modifier.height(16.dp))

    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        FilterChip(
            selected = selectedGender == "male",
            onClick = { onGenderSelected("male") },
            label = { Text("Male") },
            leadingIcon = { Icon(Icons.Default.Male, contentDescription = null) }
        )
        FilterChip(
            selected = selectedGender == "female",
            onClick = { onGenderSelected("female") },
            label = { Text("Female") },
            leadingIcon = { Icon(Icons.Default.Female, contentDescription = null) }
        )
    }

    Spacer(modifier = Modifier.height(32.dp))

    Button(
        onClick = onNext,
        enabled = selectedGender.isNotEmpty(),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text("Next")
    }
}

@Composable
private fun WeightEntry(
    weight: String,
    onWeightChanged: (String) -> Unit,
    onComplete: () -> Unit
) {
    Text(
        text = "Enter your weight",
        style = MaterialTheme.typography.titleLarge
    )

    Spacer(modifier = Modifier.height(16.dp))

    OutlinedTextField(
        value = weight,
        onValueChange = { onWeightChanged(it.filter { c -> c.isDigit() || c == '.' }) },
        label = { Text("Weight (kg)") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )

    Spacer(modifier = Modifier.height(32.dp))

    Button(
        onClick = onComplete,
        enabled = weight.toFloatOrNull() != null && weight.toFloat() > 0,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text("Get Started")
    }
}
