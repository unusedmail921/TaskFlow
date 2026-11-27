package com.taskflow.app.ui.components

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.taskflow.app.R
import com.taskflow.app.domain.model.RepeatOption
import com.taskflow.app.domain.model.SortOption
import com.taskflow.app.domain.model.Task
import com.taskflow.app.domain.model.TaskCategory
import com.taskflow.app.domain.model.TaskFilter
import com.taskflow.app.domain.model.TaskPriority
import com.taskflow.app.domain.model.TaskStatus
import com.taskflow.app.ui.theme.CategoryBillColor
import com.taskflow.app.ui.theme.CategoryFormColor
import com.taskflow.app.ui.theme.CategoryHealthColor
import com.taskflow.app.ui.theme.CategoryOtherColor
import com.taskflow.app.ui.theme.CategoryPersonalColor
import com.taskflow.app.ui.theme.CategoryPhoneColor
import com.taskflow.app.ui.theme.CategoryShoppingColor
import com.taskflow.app.ui.theme.CategoryWorkColor
import com.taskflow.app.ui.theme.PriorityHighColor
import com.taskflow.app.ui.theme.PriorityLowColor
import com.taskflow.app.ui.theme.PriorityMediumColor
import com.taskflow.app.ui.theme.StatusCompletedColor
import com.taskflow.app.ui.theme.StatusInProgressColor
import com.taskflow.app.ui.theme.StatusOverdueColor
import com.taskflow.app.ui.theme.StatusPendingColor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun TaskCategory.icon(): ImageVector = when (this) {
    TaskCategory.PHONE -> Icons.Rounded.PhoneAndroid
    TaskCategory.FORM -> Icons.Rounded.Description
    TaskCategory.BILL -> Icons.Rounded.ReceiptLong
    TaskCategory.SHOPPING -> Icons.Rounded.ShoppingCart
    TaskCategory.HEALTH -> Icons.Rounded.Favorite
    TaskCategory.WORK -> Icons.Rounded.Work
    TaskCategory.PERSONAL -> Icons.Rounded.Person
    TaskCategory.OTHER -> Icons.Rounded.Category
}

fun TaskCategory.color(): Color = when (this) {
    TaskCategory.PHONE -> CategoryPhoneColor
    TaskCategory.FORM -> CategoryFormColor
    TaskCategory.BILL -> CategoryBillColor
    TaskCategory.SHOPPING -> CategoryShoppingColor
    TaskCategory.HEALTH -> CategoryHealthColor
    TaskCategory.WORK -> CategoryWorkColor
    TaskCategory.PERSONAL -> CategoryPersonalColor
    TaskCategory.OTHER -> CategoryOtherColor
}

@StringRes
fun TaskCategory.labelRes(): Int = when (this) {
    TaskCategory.PHONE -> R.string.category_phone
    TaskCategory.FORM -> R.string.category_form
    TaskCategory.BILL -> R.string.category_bill
    TaskCategory.SHOPPING -> R.string.category_shopping
    TaskCategory.HEALTH -> R.string.category_health
    TaskCategory.WORK -> R.string.category_work
    TaskCategory.PERSONAL -> R.string.category_personal
    TaskCategory.OTHER -> R.string.category_other
}

fun TaskPriority.color(): Color = when (this) {
    TaskPriority.LOW -> PriorityLowColor
    TaskPriority.MEDIUM -> PriorityMediumColor
    TaskPriority.HIGH -> PriorityHighColor
}

@StringRes
fun TaskPriority.labelRes(): Int = when (this) {
    TaskPriority.LOW -> R.string.priority_low
    TaskPriority.MEDIUM -> R.string.priority_medium
    TaskPriority.HIGH -> R.string.priority_high
}

@StringRes
fun TaskStatus.labelRes(): Int = when (this) {
    TaskStatus.PENDING -> R.string.status_pending
    TaskStatus.IN_PROGRESS -> R.string.status_in_progress
    TaskStatus.COMPLETED -> R.string.status_completed
}

fun Task.statusColor(now: Long = System.currentTimeMillis()): Color = when {
    isOverdue(now) -> StatusOverdueColor
    status == TaskStatus.PENDING -> StatusPendingColor
    status == TaskStatus.IN_PROGRESS -> StatusInProgressColor
    else -> StatusCompletedColor
}

@StringRes
fun TaskFilter.labelRes(): Int = when (this) {
    TaskFilter.ALL -> R.string.filter_all
    TaskFilter.PENDING -> R.string.filter_pending
    TaskFilter.IN_PROGRESS -> R.string.filter_in_progress
    TaskFilter.COMPLETED -> R.string.filter_completed
    TaskFilter.OVERDUE -> R.string.filter_overdue
}

@StringRes
fun SortOption.labelRes(): Int = when (this) {
    SortOption.CUSTOM -> R.string.sort_custom
    SortOption.DUE_DATE -> R.string.sort_due_date
    SortOption.PRIORITY -> R.string.sort_priority
    SortOption.CREATED_DATE -> R.string.sort_created_date
}

@StringRes
fun RepeatOption.labelRes(): Int = when (this) {
    RepeatOption.NONE -> R.string.repeat_none
    RepeatOption.DAILY -> R.string.repeat_daily
    RepeatOption.WEEKLY -> R.string.repeat_weekly
    RepeatOption.MONTHLY -> R.string.repeat_monthly
}

fun formatDateTime(epochMillis: Long): String {
    val formatter = SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault())
    return formatter.format(Date(epochMillis))
}

fun formatDateOnly(epochMillis: Long): String {
    val formatter = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
    return formatter.format(Date(epochMillis))
}

fun formatTimeOnly(epochMillis: Long): String {
    val formatter = SimpleDateFormat("h:mm a", Locale.getDefault())
    return formatter.format(Date(epochMillis))
}
