package com.group10.duesnap.ui.list

import android.graphics.Paint
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.group10.duesnap.R
import com.group10.duesnap.data.Deadline
import com.group10.duesnap.databinding.ItemDeadlineBinding
import com.group10.duesnap.util.DateUtils

class DeadlineAdapter(
    private val onClick: (Deadline) -> Unit,
    private val onToggleDone: (Deadline) -> Unit
) : ListAdapter<Deadline, DeadlineAdapter.ViewHolder>(Diff) {

    class ViewHolder(val binding: ItemDeadlineBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        ViewHolder(ItemDeadlineBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = getItem(position)
        val b = holder.binding
        val context = b.root.context

        b.textCourse.text = item.course.ifBlank { context.getString(R.string.no_course) }
        b.textTask.text = item.task
        b.textDate.text = DateUtils.formatDateTime(item.dueMillis)

        val days = DateUtils.daysUntil(item.dueMillis)
        b.textDaysLeft.text = DateUtils.daysLabel(context, days)
        val color = when {
            item.isDone -> R.color.due_done
            days < 0 -> R.color.due_overdue
            days <= 7 -> R.color.due_soon
            else -> R.color.due_later
        }
        b.textDaysLeft.setTextColor(ContextCompat.getColor(context, color))

        // Remove the old listener before changing isChecked, or recycling triggers it
        b.checkDone.setOnCheckedChangeListener(null)
        b.checkDone.isChecked = item.isDone
        b.checkDone.setOnCheckedChangeListener { _, _ -> onToggleDone(item) }

        b.textTask.paintFlags = if (item.isDone) {
            b.textTask.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
        } else {
            b.textTask.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
        }
        b.root.alpha = if (item.isDone) 0.6f else 1f
        b.root.setOnClickListener { onClick(item) }
    }

    private object Diff : DiffUtil.ItemCallback<Deadline>() {
        override fun areItemsTheSame(oldItem: Deadline, newItem: Deadline) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: Deadline, newItem: Deadline) = oldItem == newItem
    }
}
