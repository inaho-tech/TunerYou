package app.hush.music.core.network

import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Call
import okhttp3.Callback
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.CancellableCall
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit

class ExtractorDownloader(
    private val baseClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build(),
) : Downloader() {
    override fun execute(request: Request): Response {
        val body = request.dataToSend()?.toRequestBody(null)
            ?: if (request.httpMethod() == "POST") ByteArray(0).toRequestBody(null) else null
        val builder = okhttp3.Request.Builder().url(request.url()).method(request.httpMethod(), body)
        if (!request.headers().containsKey("User-Agent")) {
            builder.header("User-Agent", USER_AGENT)
        }
        request.headers().forEach { (name, values) ->
            builder.removeHeader(name)
            values.forEach { builder.addHeader(name, it) }
        }
        val client = baseClient.newBuilder()
            .followRedirects(request.followRedirects())
            .followSslRedirects(request.followRedirects())
            .build()
        val response = client.newCall(builder.build()).execute()
        if (response.code == 429) {
            response.close()
            throw ReCaptchaException("YouTube rate limited this device", request.url())
        }
        response.use {
            val bytes = it.body?.bytes() ?: ByteArray(0)
            return Response(
                it.code,
                it.message,
                it.headers.toMultimap(),
                bytes.toString(StandardCharsets.UTF_8),
                bytes,
                it.request.url.toString(),
            )
        }
    }

    override fun executeAsync(request: Request, callback: AsyncCallback): CancellableCall {
        val body = request.dataToSend()?.toRequestBody(null)
            ?: if (request.httpMethod() == "POST") ByteArray(0).toRequestBody(null) else null
        val builder = okhttp3.Request.Builder().url(request.url()).method(request.httpMethod(), body)
        if (!request.headers().containsKey("User-Agent")) builder.header("User-Agent", USER_AGENT)
        request.headers().forEach { (name, values) ->
            builder.removeHeader(name)
            values.forEach { builder.addHeader(name, it) }
        }
        val call = baseClient.newBuilder()
            .followRedirects(request.followRedirects())
            .followSslRedirects(request.followRedirects())
            .build()
            .newCall(builder.build())
        val cancellable = CancellableCall(call)
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, error: IOException) {
                callback.onError(error)
                cancellable.setFinished()
            }

            override fun onResponse(call: Call, response: okhttp3.Response) {
                response.use {
                    try {
                        if (it.code == 429) {
                            callback.onError(ReCaptchaException("YouTube rate limited this device", request.url()))
                        } else {
                            val bytes = it.body?.bytes() ?: ByteArray(0)
                            callback.onSuccess(
                                Response(
                                    it.code,
                                    it.message,
                                    it.headers.toMultimap(),
                                    bytes.toString(StandardCharsets.UTF_8),
                                    bytes,
                                    it.request.url.toString(),
                                ),
                            )
                        }
                    } catch (error: Exception) {
                        callback.onError(error)
                    } finally {
                        cancellable.setFinished()
                    }
                }
            }
        })
        return cancellable
    }

    companion object {
        private const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 15) AppleWebKit/537.36 Chrome/128.0 Mobile Safari/537.36"
    }
}
