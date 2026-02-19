// LogsAdapter.kt
package com.receiptflow

import android.content.res.ColorStateList
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.*

data class PrintLog(val title: String, val message: String, val time: Long, val isError: Boolean)

class LogsAdapter(private val logs: List<PrintLog>) : RecyclerView.Adapter<LogsAdapter.LogViewHolder>() {

    class LogViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val title: TextView = view.findViewById(R.id.tvLogTitle)
        val msg: TextView = view.findViewById(R.id.tvLogMessage)
        val time: TextView = view.findViewById(R.id.tvLogTime)
        val icon: ImageView = view.findViewById(R.id.ivLogStatus)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): LogViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_print_log, parent, false)
        return LogViewHolder(view)
    }

    override fun onBindViewHolder(holder: LogViewHolder, position: Int) {
        val log = logs[position]
        holder.title.text = log.title
        holder.msg.text = log.message
        holder.time.text = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(log.time))

        if (log.isError) {
            holder.icon.setImageResource(R.drawable.ic_error)
            holder.icon.imageTintList = ColorStateList.valueOf(Color.parseColor("#BA1A1A"))
        } else {
            holder.icon.setImageResource(R.drawable.ic_print)
            holder.icon.imageTintList = ColorStateList.valueOf(Color.parseColor("#4CAF50"))
        }
    }

    override fun getItemCount() = logs.size
}