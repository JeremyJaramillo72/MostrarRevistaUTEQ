package com.example.mostrarrevistauteq

import android.content.Context
import android.os.Build
import android.text.Html
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import com.bumptech.glide.Glide
import com.example.mostrarrevistauteq.Modelos.Journals
import com.example.mostrarrevistauteq.Modelos.Issues
import com.example.mostrarrevistauteq.Modelos.Pubs

// ==========================================
// JOURNAL LIST ADAPTER
// ==========================================
class JournalAdapter(
    private val context: Context,
    private var journals: List<Journals>
) : BaseAdapter() {

    fun updateData(newJournals: List<Journals>) {
        journals = newJournals
        notifyDataSetChanged()
    }

    override fun getCount(): Int = journals.size

    override fun getItem(position: Int): Any = journals[position]

    override fun getItemId(position: Int): Long = position.toLong()

    override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
        val view = convertView ?: LayoutInflater.from(context).inflate(R.layout.item_journal, parent, false)
        val journal = journals[position]

        val ivCover = view.findViewById<ImageView>(R.id.ivJournalCover)
        val tvName = view.findViewById<TextView>(R.id.tvJournalName)
        val tvAbbrev = view.findViewById<TextView>(R.id.tvJournalAbbrev)
        val tvDescription = view.findViewById<TextView>(R.id.tvJournalDescription)

        tvName.text = journal.name
        tvAbbrev.text = journal.abbreviation

        // Parse HTML content in description
        val parsedDesc = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            Html.fromHtml(journal.description, Html.FROM_HTML_MODE_LEGACY)
        } else {
            @Suppress("DEPRECATION")
            Html.fromHtml(journal.description)
        }
        tvDescription.text = parsedDesc.toString().trim()

        // Load thumbnail with Glide
        Glide.with(context)
            .load(journal.portada)
            .placeholder(android.R.drawable.ic_menu_gallery)
            .error(android.R.drawable.ic_menu_report_image)
            .into(ivCover)

        return view
    }
}

// ==========================================
// ISSUE LIST ADAPTER
// ==========================================
class IssueAdapter(
    private val context: Context,
    private var issues: List<Issues>
) : BaseAdapter() {

    fun updateData(newIssues: List<Issues>) {
        issues = newIssues
        notifyDataSetChanged()
    }

    override fun getCount(): Int = issues.size

    override fun getItem(position: Int): Any = issues[position]

    override fun getItemId(position: Int): Long = position.toLong()

    override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
        val view = convertView ?: LayoutInflater.from(context).inflate(R.layout.item_issue, parent, false)
        val issue = issues[position]

        val ivCover = view.findViewById<ImageView>(R.id.ivIssueCover)
        val tvTitle = view.findViewById<TextView>(R.id.tvIssueTitle)
        val tvVolNumYear = view.findViewById<TextView>(R.id.tvIssueVolNumYear)
        val tvDate = view.findViewById<TextView>(R.id.tvIssueDate)
        val tvDoi = view.findViewById<TextView>(R.id.tvIssueDoi)

        tvTitle.text = issue.title
        
        // Format details: Vol. X - Nro. Y (Year)
        tvVolNumYear.text = "Volumen ${issue.volume} - Nro. ${issue.number} (${issue.year})"
        tvDate.text = "Publicado: ${issue.date_published}"
        tvDoi.text = issue.doi

        // Load cover with Glide
        Glide.with(context)
            .load(issue.cover)
            .placeholder(android.R.drawable.ic_menu_gallery)
            .error(android.R.drawable.ic_menu_report_image)
            .into(ivCover)

        return view
    }
}


class PubAdapter(
    private val context: Context,
    private var pubs: List<Pubs>,
    private val onDoiClick: (Pubs) -> Unit
) : BaseAdapter() {

    fun updateData(newPubs: List<Pubs>) {
        pubs = newPubs
        notifyDataSetChanged()
    }

    override fun getCount(): Int = pubs.size

    override fun getItem(position: Int): Any = pubs[position]

    override fun getItemId(position: Int): Long = position.toLong()

    override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
        val view = convertView ?: LayoutInflater.from(context).inflate(R.layout.item_pub, parent, false)
        val pub = pubs[position]

        val tvSection = view.findViewById<TextView>(R.id.tvPubSection)
        val tvTitle = view.findViewById<TextView>(R.id.tvPubTitle)
        val tvAuthors = view.findViewById<TextView>(R.id.tvPubAuthors)
        val tvAbstract = view.findViewById<TextView>(R.id.tvPubAbstract)
        val btnViewDoi = view.findViewById<Button>(R.id.btnViewDoi)

        tvSection.text = pub.section
        tvTitle.text = pub.title

        // Format authors list
        val authorsString = pub.authors.joinToString(separator = ", ") { it.nombres }
        tvAuthors.text = if (authorsString.isNotEmpty()) "Por: $authorsString" else "Autores no registrados"

        // Parse HTML abstract
        val parsedAbstract = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            Html.fromHtml(pub.abstract, Html.FROM_HTML_MODE_LEGACY)
        } else {
            @Suppress("DEPRECATION")
            Html.fromHtml(pub.abstract)
        }
        tvAbstract.text = parsedAbstract.toString().trim()

        // DOI click listener
        btnViewDoi.setOnClickListener {
            onDoiClick(pub)
        }

        return view
    }
}
