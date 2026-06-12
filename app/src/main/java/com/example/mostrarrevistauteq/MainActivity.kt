package com.example.mostrarrevistauteq

import android.content.Intent
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import com.android.volley.Request
import com.android.volley.RequestQueue
import com.android.volley.toolbox.StringRequest
import com.android.volley.toolbox.Volley
import com.example.mostrarrevistauteq.Modelos.Author
import com.example.mostrarrevistauteq.Modelos.Galley
import com.example.mostrarrevistauteq.Modelos.Issues
import com.example.mostrarrevistauteq.Modelos.Journals
import com.example.mostrarrevistauteq.Modelos.Pubs
import com.example.mostrarrevistauteq.databinding.ActivityMainBinding
import org.json.JSONArray
import java.security.SecureRandom
import java.security.cert.X509Certificate
import javax.net.ssl.HttpsURLConnection
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManager
import javax.net.ssl.X509TrustManager

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var requestQueue: RequestQueue

    private lateinit var journalAdapter: JournalAdapter
    private lateinit var issueAdapter: IssueAdapter
    private lateinit var pubAdapter: PubAdapter

    enum class Screen { JOURNALS, ISSUES, PUBS }
    private var currentScreen = Screen.JOURNALS

    private var originalNavigationIcon: Drawable? = null
    private var selectedJournalName: String = ""
    private var selectedIssueTitle: String = ""

    private val backPressedCallback = object : OnBackPressedCallback(false) {
        override fun handleOnBackPressed() {
            navigateBack()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        handleSSLHandshake()

        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)
        originalNavigationIcon = binding.toolbar.navigationIcon
        binding.toolbar.setNavigationOnClickListener {
            if (currentScreen != Screen.JOURNALS) {
                navigateBack()
            }
        }

        requestQueue = Volley.newRequestQueue(this)

        onBackPressedDispatcher.addCallback(this, backPressedCallback)

        setupListViews()

        fetchJournals()
    }

    private fun setupListViews() {
        journalAdapter = JournalAdapter(this, emptyList())
        binding.lvJournals.adapter = journalAdapter
        binding.lvJournals.setOnItemClickListener { _, _, position, _ ->
            val journal = journalAdapter.getItem(position) as Journals
            selectedJournalName = journal.name
            fetchIssues(journal.journal_id)
        }

        issueAdapter = IssueAdapter(this, emptyList())
        binding.lvIssues.adapter = issueAdapter
        binding.lvIssues.setOnItemClickListener { _, _, position, _ ->
            val issue = issueAdapter.getItem(position) as Issues
            selectedIssueTitle = "Vol. ${issue.volume} Nro. ${issue.number}"
            fetchPubs(issue.issue_id)
        }

        pubAdapter = PubAdapter(this, emptyList()) { pub ->
            openDoiLink(pub.doi)
        }
        binding.lvPubs.adapter = pubAdapter
    }

    private fun handleSSLHandshake() {
        try {
            val trustAllCerts = arrayOf<TrustManager>(object : X509TrustManager {
                override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) {}
                override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {}
                override fun getAcceptedIssuers(): Array<X509Certificate> = arrayOf()
            })

            val sc = SSLContext.getInstance("SSL")
            sc.init(null, trustAllCerts, SecureRandom())
            HttpsURLConnection.setDefaultSSLSocketFactory(sc.getSocketFactory())
            HttpsURLConnection.setDefaultHostnameVerifier { _, _ -> true }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }



    private fun fetchJournals() {
        showLoading(true)
        val url = "https://revistas.uteq.edu.ec/ws/journals.php"

        val stringRequest = StringRequest(
            Request.Method.GET, url,
            { response ->
                showLoading(false)
                val jsonArray = tryParseArray(response)
                val list = parseJournals(jsonArray)
                
                if (list.isEmpty()) {
                    showEmptyState("No se encontraron revistas.")
                } else {
                    hideEmptyState()
                    journalAdapter.updateData(list)
                }
                updateScreenState(Screen.JOURNALS, list.isEmpty())
            },
            { error ->
                showLoading(false)
                val errMsg = error.message ?: error.toString()
                showEmptyState("Error al conectar:\n$errMsg")
                Toast.makeText(this, "Error de red al cargar revistas", Toast.LENGTH_LONG).show()
                updateScreenState(Screen.JOURNALS, true)
            }
        )

        requestQueue.add(stringRequest)
    }

    private fun fetchIssues(journalId: String) {
        showLoading(true)
        val url = "https://revistas.uteq.edu.ec/ws/issues.php?j_id=$journalId"

        val stringRequest = StringRequest(
            Request.Method.GET, url,
            { response ->
                showLoading(false)
                val jsonArray = tryParseArray(response)
                val list = parseIssues(jsonArray)
                
                if (list.isEmpty()) {
                    showEmptyState("Esta revista no tiene volúmenes cargados.")
                } else {
                    hideEmptyState()
                    issueAdapter.updateData(list)
                }
                updateScreenState(Screen.ISSUES, list.isEmpty())
            },
            { error ->
                showLoading(false)
                val errMsg = error.message ?: error.toString()
                showEmptyState("Error al cargar volúmenes:\n$errMsg")
                Toast.makeText(this, "Error de red al cargar volúmenes", Toast.LENGTH_LONG).show()
                updateScreenState(Screen.ISSUES, true)
            }
        )

        requestQueue.add(stringRequest)
    }

    private fun fetchPubs(issueId: String) {
        showLoading(true)
        val url = "https://revistas.uteq.edu.ec/ws/pubs.php?i_id=$issueId"

        val stringRequest = StringRequest(
            Request.Method.GET, url,
            { response ->
                showLoading(false)
                val jsonArray = tryParseArray(response)
                val list = parsePubs(jsonArray)
                
                if (list.isEmpty()) {
                    showEmptyState("Esta edición no contiene artículos.")
                } else {
                    hideEmptyState()
                    pubAdapter.updateData(list)
                }
                updateScreenState(Screen.PUBS, list.isEmpty())
            },
            { error ->
                showLoading(false)
                val errMsg = error.message ?: error.toString()
                showEmptyState("Error al cargar artículos:\n$errMsg")
                Toast.makeText(this, "Error de red al cargar artículos", Toast.LENGTH_LONG).show()
                updateScreenState(Screen.PUBS, true)
            }
        )

        requestQueue.add(stringRequest)
    }


    private fun tryParseArray(response: String): JSONArray {
        try {
            val sanitized = sanitizeJson(response)
            return JSONArray(sanitized)
        } catch (e: Exception) {
            try {
                val utf8 = String(response.toByteArray(Charsets.ISO_8859_1), Charsets.UTF_8)
                val sanitized = sanitizeJson(utf8)
                return JSONArray(sanitized)
            } catch (e2: Exception) {
                try {
                    return JSONArray(response)
                } catch (e3: Exception) {
                    return JSONArray()
                }
            }
        }
    }

    private fun sanitizeJson(jsonString: String): String {
        val startIndex = jsonString.indexOf("[")
        if (startIndex != -1) {
            return jsonString.substring(startIndex)
        }
        return jsonString
    }

    private fun parseJournals(array: JSONArray): List<Journals> {
        val list = mutableListOf<Journals>()
        try {
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                list.add(
                    Journals(
                        journal_id = obj.optString("journal_id", ""),
                        portada = obj.optString("portada", ""),
                        abbreviation = obj.optString("abbreviation", ""),
                        description = obj.optString("description", ""),
                        name = obj.optString("name", "")
                    )
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return list
    }

    private fun parseIssues(array: JSONArray): List<Issues> {
        val list = mutableListOf<Issues>()
        try {
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                list.add(
                    Issues(
                        issue_id = obj.optString("issue_id", ""),
                        volume = obj.optString("volume", ""),
                        number = obj.optString("number", ""),
                        year = obj.optString("year", ""),
                        date_published = obj.optString("date_published", ""),
                        title = obj.optString("title", ""),
                        doi = obj.optString("doi", ""),
                        cover = obj.optString("cover", "")
                    )
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return list
    }

    private fun parsePubs(array: JSONArray): List<Pubs> {
        val list = mutableListOf<Pubs>()
        try {
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)

                val galeysList = mutableListOf<Galley>()
                val galeysArray = obj.optJSONArray("galeys")
                if (galeysArray != null) {
                    for (j in 0 until galeysArray.length()) {
                        val gObj = galeysArray.getJSONObject(j)
                        galeysList.add(
                            Galley(
                                galley_id = gObj.optString("galley_id", ""),
                                label = gObj.optString("label", ""),
                                file_id = gObj.optString("file_id", ""),
                                UrlViewGalley = gObj.optString("UrlViewGalley", "")
                            )
                        )
                    }
                }

                val keywordsList = mutableListOf<String>()
                val keywordsArray = obj.optJSONArray("keywords")
                if (keywordsArray != null) {
                    for (j in 0 until keywordsArray.length()) {
                        val kObj = keywordsArray.getJSONObject(j)
                        val keywordVal = kObj.optString("keyword", "")
                        if (keywordVal.isNotEmpty()) {
                            keywordsList.add(keywordVal)
                        }
                    }
                }

                val authorsList = mutableListOf<Author>()
                val authorsArray = obj.optJSONArray("authors")
                if (authorsArray != null) {
                    for (j in 0 until authorsArray.length()) {
                        val aObj = authorsArray.getJSONObject(j)
                        authorsList.add(
                            Author(
                                nombres = aObj.optString("nombres", ""),
                                filiacion = aObj.optString("filiacion", ""),
                                email = aObj.optString("email", "")
                            )
                        )
                    }
                }

                list.add(
                    Pubs(
                        section = obj.optString("section", ""),
                        publication_id = obj.optString("publication_id", ""),
                        title = obj.optString("title", ""),
                        doi = obj.optString("doi", ""),
                        abstract = obj.optString("abstract", ""),
                        date_published = obj.optString("date_published", ""),
                        submission_id = obj.optString("submission_id", ""),
                        section_id = obj.optString("section_id", ""),
                        seq = obj.optString("seq", ""),
                        galeys = galeysList,
                        keywords = keywordsList,
                        authors = authorsList
                    )
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return list
    }


    private fun updateScreenState(state: Screen, isEmpty: Boolean = false) {
        currentScreen = state
        if (!isEmpty) {
            hideEmptyState()
        }

        when (state) {
            Screen.JOURNALS -> {
                binding.lvJournals.visibility = if (isEmpty) View.GONE else View.VISIBLE
                binding.lvIssues.visibility = View.GONE
                binding.lvPubs.visibility = View.GONE

                binding.toolbar.title = "Revistas UTEQ"
                binding.toolbar.subtitle = "Catálogo Científico"
                binding.toolbar.navigationIcon = null

                backPressedCallback.isEnabled = false
            }
            Screen.ISSUES -> {
                binding.lvJournals.visibility = View.GONE
                binding.lvIssues.visibility = if (isEmpty) View.GONE else View.VISIBLE
                binding.lvPubs.visibility = View.GONE

                binding.toolbar.title = "Ediciones / Volúmenes"
                binding.toolbar.subtitle = selectedJournalName
                binding.toolbar.navigationIcon = originalNavigationIcon

                backPressedCallback.isEnabled = true
            }
            Screen.PUBS -> {
                binding.lvJournals.visibility = View.GONE
                binding.lvIssues.visibility = View.GONE
                binding.lvPubs.visibility = if (isEmpty) View.GONE else View.VISIBLE

                binding.toolbar.title = "Artículos"
                binding.toolbar.subtitle = selectedIssueTitle
                binding.toolbar.navigationIcon = originalNavigationIcon

                backPressedCallback.isEnabled = true
            }
        }
    }

    private fun navigateBack() {
        when (currentScreen) {
            Screen.PUBS -> {
                updateScreenState(Screen.ISSUES)
            }
            Screen.ISSUES -> {
                updateScreenState(Screen.JOURNALS)
            }
            Screen.JOURNALS -> {

            }
        }
    }

    private fun openDoiLink(url: String) {
        if (url.isEmpty()) {
            Toast.makeText(this, "Enlace DOI no disponible", Toast.LENGTH_SHORT).show()
            return
        }
        
        val intentUri = if (url.startsWith("http://") || url.startsWith("https://")) {
            Uri.parse(url)
        } else {
            Uri.parse("https://doi.org/$url")
        }

        try {
            val browserIntent = Intent(Intent.ACTION_VIEW, intentUri)
            startActivity(browserIntent)
        } catch (e: Exception) {
            Toast.makeText(this, "No se puede abrir el navegador para: $intentUri", Toast.LENGTH_LONG).show()
        }
    }


    private fun showLoading(isLoading: Boolean) {
        binding.progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
        if (isLoading) {
            binding.layoutEmptyState.visibility = View.GONE
        }
    }

    private fun showEmptyState(message: String) {
        binding.layoutEmptyState.visibility = View.VISIBLE
        binding.tvEmptyState.text = message
        
        binding.lvJournals.visibility = View.GONE
        binding.lvIssues.visibility = View.GONE
        binding.lvPubs.visibility = View.GONE
    }

    private fun hideEmptyState() {
        binding.layoutEmptyState.visibility = View.GONE
    }
}