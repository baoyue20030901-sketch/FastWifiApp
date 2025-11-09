package com.example.fastwifi

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class WifiAdapter(
    private var items: List<WifiItem>,
    private val onConnect: (WifiItem) -> Unit
) : RecyclerView.Adapter<WifiAdapter.VH>() {

    inner class VH(view: View) : RecyclerView.ViewHolder(view) {
        val tvSsid: TextView = view.findViewById(R.id.tvSsid)
        val tvDetails: TextView = view.findViewById(R.id.tvDetails)
        val btnConnect: Button = view.findViewById(R.id.btnConnect)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_wifi, parent, false)
        return VH(view)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val w = items[position]
        holder.tvSsid.text = w.ssid
        holder.tvDetails.text = "${w.capabilities} • RSSI: ${w.level}"
        holder.btnConnect.setOnClickListener { onConnect(w) }
    }

    override fun getItemCount(): Int = items.size

    fun update(newList: List<WifiItem>) {
        items = newList
        notifyDataSetChanged()
    }
}
