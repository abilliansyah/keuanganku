package com.keuanganku.app.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AddCard
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.ui.graphics.vector.ImageVector
import com.keuanganku.app.data.TransactionType

object CategoryIcons {
    fun iconFor(categoryName: String, type: TransactionType): ImageVector {
        return when (categoryName.trim().lowercase()) {
            "makan", "makanan", "minuman", "kopi", "ngopi" -> Icons.Rounded.Restaurant
            "transport", "transportasi", "bensin", "parkir" -> Icons.Rounded.DirectionsCar
            "belanja", "kebutuhan" -> Icons.Rounded.ShoppingBag
            "tagihan", "listrik", "internet", "pulsa" -> Icons.AutoMirrored.Rounded.ReceiptLong
            "hiburan", "nonton", "game" -> Icons.Rounded.Movie
            "kesehatan", "obat", "dokter" -> Icons.Rounded.LocalHospital
            "gaji", "upah" -> Icons.Rounded.Payments
            "tambahan", "bonus", "freelance" -> Icons.Rounded.AddCard
            "saldo awal", "tabungan" -> Icons.Rounded.AccountBalance
            else -> if (type == TransactionType.INCOME) Icons.Rounded.Savings else Icons.Rounded.Category
        }
    }
}
