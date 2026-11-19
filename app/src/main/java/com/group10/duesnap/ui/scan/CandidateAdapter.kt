package com.group10.duesnap.ui.scan

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.RecyclerView
import com.group10.duesnap.data.DeadlineCandidate
import com.group10.duesnap.databinding.ItemCandidateBinding
import com.group10.duesnap.util.DateUtils

/**
 * Editable list on the Review screen. Edits are written straight into the
 * DeadlineCandidate objects, which the ScanViewModel saves later.
 */
class CandidateAdapter(
    private val items: List<DeadlineCandidate>,
    private val onPickDate: (position: Int) -> Unit
) : RecyclerView.Adapter<CandidateAdapter.ViewHolder>() {

    inner class ViewHolder(val binding: ItemCandidateBinding) : RecyclerView.ViewHolder(binding.root) {
        var isBinding = false

        private fun current(): DeadlineCandidate? =
            if (isBinding) null else items.getOrNull(bindingAdapterPosition)

        init {
            binding.inputCourse.doAfterTextChanged { current()?.course = it?.toString().orEmpty() }
            binding.inputTask.doAfterTextChanged { current()?.task = it?.toString().orEmpty() }
            binding.inputRemind.doAfterTextChanged {
                current()?.remindDaysBefore = it?.toString()?.toIntOrNull()?.coerceIn(0, 30) ?: 0
            }
            binding.checkInclude.setOnCheckedChangeListener { _, checked -> current()?.include = checked }
            binding.buttonDate.setOnClickListener {
                val position = bindingAdapterPosition
                if (position != RecyclerView.NO_POSITION) onPickDate(position)
            }
        }
    }

    override fun getItemCount() = items.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        ViewHolder(ItemCandidateBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val c = items[position]
        val b = holder.binding
        holder.isBinding = true          // ignore text watchers while filling in values
        b.checkInclude.isChecked = c.include
        b.inputCourse.setText(c.course)
        b.inputTask.setText(c.task)
        b.inputRemind.setText(c.remindDaysBefore.toString())
        b.buttonDate.text = DateUtils.formatDateTime(c.dueMillis)
        b.textSource.text = c.sourceText
        b.textSource.isVisible = c.sourceText.isNotBlank()
        holder.isBinding = false
    }
}
