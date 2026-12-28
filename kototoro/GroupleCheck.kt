import kotlinx.coroutines.runBlocking
import okhttp3.*
import okhttp3.ResponseBody.Companion.toResponseBody
import okhttp3.MediaType.Companion.toMediaType
import org.koitharu.kotatsu.parsers.*
import org.koitharu.kotatsu.parsers.bitmap.Bitmap
import org.koitharu.kotatsu.parsers.config.*
import org.koitharu.kotatsu.parsers.model.*

private class Wrapped(val original: MangaSource) : MangaSource by original

private class Fixture : MangaLoaderContext() {
    var requests = 0
    var redirects = 0
    var wrongTarget = false
    override val cookieJar = CookieJar.NO_COOKIES
    override val httpClient = OkHttpClient.Builder().addInterceptor { chain ->
        requests++
        val html = """<html><script>rm_h.readerInit( 0,[["img.example","","/page.jpg"]],0,[{"path":"img.example"}]);</script></html>"""
        Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1)
            .code(200).message("OK").body(html.toResponseBody("text/html".toMediaType())).build()
    }.build()
    fun parser(site: MangaParserSource) = Class.forName("org.koitharu.kotatsu.parsers.MangaParserFactoryKt")
        .getMethod("newParser", MangaParserSource::class.java, MangaLoaderContext::class.java)
        .invoke(null, site, this) as MangaParser
    override fun newParserInstance(source: MangaSource): MangaParser {
        check(++redirects <= 1) { "Repeated redirect for ${source.name}" }
        return parser(if (wrongTarget) MangaParserSource.SEIMANGA else MangaParserSource.valueOf(source.name))
    }
    override fun getConfig(source: MangaSource) = object : MangaSourceConfig {
        override fun <T> get(key: ConfigKey<T>): T = key.defaultValue
    }
    override fun newLinkResolver(link: HttpUrl): Nothing = error("unexpected resolver")
    override suspend fun evaluateJs(script: String): Nothing = error("unexpected JS")
    override suspend fun evaluateJs(baseUrl: String, script: String, timeout: Long): Nothing = error("unexpected JS")
    override fun createBitmap(width: Int, height: Int): Bitmap = error("unexpected bitmap")
    override fun redrawImageResponse(response: Response, redraw: (Bitmap) -> Bitmap): Response = error("unexpected redraw")
}

fun main() = runBlocking {
    val sites = listOf("SEIMANGA", "MINTMANGA", "READMANGA_RU", "USAGI", "SELFMANGA", "ALLHENTAI").map { MangaParserSource.valueOf(it) }
    fun chapter(src: MangaSource) = MangaChapter(1L, null, 1f, 1, "/test/vol1/1", null, 0L, null, src)
    for (site in sites) for (source in listOf(site, Wrapped(site))) {
        val f = Fixture()
        val page = f.parser(site).getPages(chapter(source)).single()
        check(f.redirects == 0 && f.requests == 1 && page.url.endsWith("/page.jpg"))
    }
    val f = Fixture()
    val page = f.parser(sites.first()).getPages(chapter(Wrapped(sites[1]))).single()
    check(f.redirects == 1 && f.requests == 1 && page.source.name == sites[1].name)
    val bad = Fixture().apply { wrongTarget = true }
    val ex = runCatching { bad.parser(sites.first()).getPages(chapter(Wrapped(sites[1]))) }.exceptionOrNull()
    check(ex is IllegalStateException && ex.message.orEmpty().contains("wrong source") && bad.requests == 0)
    println("PASS: 12 direct/wrapped cases, cross-site redirect and wrong-target guard")
}
