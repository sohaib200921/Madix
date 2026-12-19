package com.madixnexus.desktop.core.os

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Base64
import java.util.concurrent.TimeUnit

/** موقع الجهاز من خدمة الموقع في ويندوز (Windows.Devices.Geolocation)، عبر PowerShell المدمج */
object WindowsLocation {
    sealed interface Result {
        data class Ok(val lat: Double, val lng: Double) : Result
        data object Denied : Result
        data object Failed : Result
    }

    val supported: Boolean get() = Os.windows

    private const val SCRIPT = """
${'$'}ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Runtime.WindowsRuntime
${'$'}asTask = ([System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object { ${'$'}_.Name -eq 'AsTask' -and ${'$'}_.GetParameters().Count -eq 1 -and ${'$'}_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' })[0]
function Await(${'$'}op, ${'$'}type) { ${'$'}t = ${'$'}asTask.MakeGenericMethod(${'$'}type).Invoke(${'$'}null, @(${'$'}op)); ${'$'}null = ${'$'}t.Wait(-1); ${'$'}t.Result }
${'$'}null = [Windows.Devices.Geolocation.Geolocator, Windows.Devices.Geolocation, ContentType = WindowsRuntime]
${'$'}access = Await ([Windows.Devices.Geolocation.Geolocator]::RequestAccessAsync()) ([Windows.Devices.Geolocation.GeolocationAccessStatus])
if (${'$'}access -ne 'Allowed') { 'DENIED'; exit }
${'$'}g = New-Object Windows.Devices.Geolocation.Geolocator
${'$'}g.DesiredAccuracy = 'High'
${'$'}p = Await (${'$'}g.GetGeopositionAsync()) ([Windows.Devices.Geolocation.Geoposition])
${'$'}c = ${'$'}p.Coordinate.Point.Position
'OK ' + ${'$'}c.Latitude.ToString([Globalization.CultureInfo]::InvariantCulture) + ' ' + ${'$'}c.Longitude.ToString([Globalization.CultureInfo]::InvariantCulture)
"""

    suspend fun current(): Result = withContext(Dispatchers.IO) {
        if (!Os.windows) return@withContext Result.Failed
        runCatching {
            val encoded = Base64.getEncoder().encodeToString(SCRIPT.toByteArray(Charsets.UTF_16LE))
            val p = ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive", "-ExecutionPolicy", "Bypass", "-WindowStyle", "Hidden", "-EncodedCommand", encoded)
                .redirectErrorStream(true).start()
            val out = p.inputStream.bufferedReader().readText()
            if (!p.waitFor(40, TimeUnit.SECONDS)) {
                p.destroyForcibly()
                return@runCatching Result.Failed
            }
            val line = out.lines().map { it.trim() }.lastOrNull { it.startsWith("OK ") || it == "DENIED" } ?: return@runCatching Result.Failed
            if (line == "DENIED") return@runCatching Result.Denied
            val parts = line.removePrefix("OK ").split(' ')
            val lat = parts.getOrNull(0)?.toDoubleOrNull()
            val lng = parts.getOrNull(1)?.toDoubleOrNull()
            if (lat == null || lng == null || (lat == 0.0 && lng == 0.0)) Result.Failed else Result.Ok(lat, lng)
        }.getOrDefault(Result.Failed)
    }
}
