package com.randall.mialacena.billing

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun ProHeaderButton(
    isPro: Boolean,
    priceText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = if (isPro) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.primaryContainer
        }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = if (isPro) Icons.Default.CheckCircle else Icons.Default.WorkspacePremium,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = if (isPro) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    MaterialTheme.colorScheme.onPrimaryContainer
                }
            )
            Text(
                text = if (isPro) "PRO" else priceText,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (isPro) {
                    MaterialTheme.colorScheme.onSecondaryContainer
                } else {
                    MaterialTheme.colorScheme.onPrimaryContainer
                }
            )
        }
    }
}

@Composable
fun ProStatusCard(
    billingState: BillingUiState,
    onBuyClick: () -> Unit,
    onRestoreClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (billingState.isPro) {
                        Icons.Default.CheckCircle
                    } else {
                        Icons.Default.WorkspacePremium
                    },
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = if (billingState.isPro) "Mi Alacena Pro activa" else "Versión Gratuita",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                text = if (billingState.isPro) {
                    "Tienes inventario ilimitado, escaneo OCR sin límites y familia completa."
                } else {
                    "Free: hasta ${FeatureLimits.FREE_MAX_PRODUCTS} productos, ${FeatureLimits.FREE_MAX_OCR_SCANS} escaneos OCR y ${FeatureLimits.FREE_MAX_FAMILY_MEMBERS} integrante."
                },
                style = MaterialTheme.typography.bodyMedium
            )

            if (!billingState.statusMessage.isNullOrBlank()) {
                Text(
                    text = billingState.statusMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!billingState.isPro) {
                    Button(
                        onClick = onBuyClick,
                        enabled = !billingState.isLoading,
                        modifier = Modifier.weight(1f)
                    ) {
                        if (billingState.isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Default.LockOpen, contentDescription = null)
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(billingState.priceText)
                        }
                    }
                }

                OutlinedButton(
                    onClick = onRestoreClick,
                    enabled = !billingState.isLoading,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null)
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Restaurar")
                }
            }
        }
    }
}

@Composable
fun ProPaywallDialog(
    billingState: BillingUiState,
    reasonText: String,
    onDismiss: () -> Unit,
    onBuyClick: () -> Unit,
    onRestoreClick: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.WorkspacePremium,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(if (billingState.isPro) "Mi Alacena Pro activa" else "Desbloquear Mi Alacena Pro")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(reasonText, style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text("• Productos ilimitados en la alacena", style = MaterialTheme.typography.bodySmall)
                Text("• Escaneo OCR de facturas largas y listas sin límite", style = MaterialTheme.typography.bodySmall)
                Text("• Integrantes ilimitados en Familia y alergias", style = MaterialTheme.typography.bodySmall)
                Text("• Pago único desde Google Play (sin suscripciones)", style = MaterialTheme.typography.bodySmall)
                if (!billingState.statusMessage.isNullOrBlank()) {
                    Text(
                        text = billingState.statusMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (billingState.isPro) {
                        onDismiss()
                    } else {
                        onBuyClick()
                    }
                },
                enabled = !billingState.isLoading
            ) {
                if (billingState.isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(if (billingState.isPro) "Listo" else billingState.priceText)
                }
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onRestoreClick, enabled = !billingState.isLoading) {
                    Text("Restaurar")
                }
                TextButton(onClick = onDismiss) {
                    Text("Cerrar")
                }
            }
        }
    )
}