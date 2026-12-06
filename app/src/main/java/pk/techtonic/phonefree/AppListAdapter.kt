package pk.techtonic.phonefree

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

data class AppEntry(val packageName: String, val label: String, var checked: Boolean)

class AppListAdapter(
    private val items: List<AppEntry>,
    private val onToggle: (AppEntry) -> Boolean
) : RecyclerView.Adapter<AppListAdapter.Holder>() {

    class Holder(view: View) : RecyclerView.ViewHolder(view) {
        val check: CheckBox = view.findViewById(R.id.app_check)
        val name: TextView = view.findViewById(R.id.app_name)
        val pkg: TextView = view.findViewById(R.id.app_pkg)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_app, parent, false)
        return Holder(view)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val item = items[position]
        holder.name.text = item.label
        holder.pkg.text = item.packageName
        holder.check.setOnCheckedChangeListener(null)
        holder.check.isChecked = item.checked
        holder.check.setOnCheckedChangeListener { _, isChecked ->
            val was = item.checked
            item.checked = isChecked
            if (!onToggle(item)) {
                item.checked = was
                holder.check.isChecked = was
            }
        }
        holder.itemView.setOnClickListener {
            holder.check.isChecked = !holder.check.isChecked
        }
    }

    override fun getItemCount(): Int = items.size
}
