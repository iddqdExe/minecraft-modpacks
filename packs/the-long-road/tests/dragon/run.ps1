# PowerShell 7. Отдельный сервер в dist, jar загружаются напрямую по исходным путям.
param(
    [Parameter(Mandatory)][string]$Server,
    [Parameter(Mandatory)][string]$Stellarity,
    [Parameter(Mandatory)][string]$TrueEnding,
    [Parameter(Mandatory)][string]$WithBuild,
    [string]$Jdk = "$HOME/.gradle/jdks/eclipse_adoptium-25-amd64-windows.2",
    [ValidateSet('pair','setting','true','stellarity')][string]$Case = 'pair',
    [int]$Seed = 606042650
)
$ErrorActionPreference = 'Stop'
$root = (Resolve-Path "$PSScriptRoot/../../../..").Path
$pack = "$root/packs/the-long-road/pack"
$work = "$root/dist/dragon/$Case-$Seed-$([Guid]::NewGuid().ToString('N').Substring(0,8))"
$Server = (Resolve-Path -LiteralPath $Server).Path
$WithBuild = (Resolve-Path -LiteralPath $WithBuild).Path
$Jdk = (Resolve-Path -LiteralPath $Jdk).Path
$api = "$Server/mods/fabric-api-0.169.0+26.3.jar"
$mods = @()
function Get-VerifiedJar($File,$Hash) {
    $file = (Resolve-Path -LiteralPath $File).Path
    if ((Get-FileHash -LiteralPath $file -Algorithm SHA512).Hash -ne $Hash) { throw "SHA-512 $file" }
    Write-Host "SHA-512 $Hash $file"
    return $file
}
$mods += Get-VerifiedJar $api 'de3cf06d71059aeaf57f8e24ef32ca32316ef0d97b499998797807c30d87509868dad221d752658d50f0a4940342cd4dbe11ded3aa7a04b8c9c3c2c2c86b6772'
if ($Case -ne 'true') {
    $mods += Get-VerifiedJar $Stellarity '77cc4ce50313f9051ddbfad5a9062b98edb4d596dba222c9c4df4a88ebcb68b08b5fa709432c6df44359e381568c7cb1c7cc8208983c772fb6182aa9443e33d1'
}
if ($Case -ne 'stellarity') {
    $mods += Get-VerifiedJar $TrueEnding '3c448c037fb9c45c330c6c192650e203c40e0981519da487f6c936e4f9aacadb8f09c31c887ff43b9ff10069ee3aa1f30270e2822738a2fbc97bca2fe71427e8'
}

# Локальный стенд Fabric с уже принятым EULA и распакованными библиотеками.
function Read-JarText($Zip,$Entry) {
    $reader = [IO.StreamReader]::new($Zip.GetEntry($Entry).Open())
    try { $reader.ReadToEnd() } finally { $reader.Dispose() }
}
if ((Get-Content "$Server/eula.txt" -Raw).Trim() -ne 'eula=true') { throw 'Нужен готовый стенд' }
$launcher = [IO.Compression.ZipFile]::OpenRead("$Server/.fabric/server/fabric-loader-server-0.20.1-minecraft-26.3.jar")
$bundle = [IO.Compression.ZipFile]::OpenRead("$Server/.fabric/server/26.3-server.jar")
try {
    $manifest = (Read-JarText $launcher META-INF/MANIFEST.MF) -replace "\r?\n ",''
    if ($manifest -notmatch '(?m)^Class-Path: (.+)') { throw 'Не найден загрузчик' }
    $cp = foreach ($lib in $Matches[1].Trim().Split(' ')) { (Resolve-Path "$Server/.fabric/server/$lib").Path }
    foreach ($group in 'versions','libraries') {
        foreach ($row in (Read-JarText $bundle "META-INF/$group.list").Trim() -split '\r?\n') {
            $hash,$id,$name = $row.Split([char]9)
            $lib = "$Server/$group/$name"
            if ((Get-FileHash $lib).Hash -ne $hash) { throw $name }
            $cp += $lib
        }
    }
} finally { $launcher.Dispose(); $bundle.Dispose() }
$apiLibs = foreach ($lib in 'fabric-api-base','fabric-lifecycle-events-v1') {
    Get-ChildItem "$HOME/.gradle/caches/modules-2/files-2.1/net.fabricmc.fabric-api/$lib" -Recurse -Filter '*.jar' |
        Where-Object Name -NotMatch 'sources|javadoc' | Select-Object -ExpandProperty FullName
}
Write-Host $work
$dp = "$work/world/datapacks/sbs-core"
$src = "$pack/datapacks/sbs-core"
New-Item -ItemType Directory -Path "$work/tmp","$work/home","$work/classes","$work/mods",$dp | Out-Null
Copy-Item "$Server/eula.txt" $work
Copy-Item "$src/pack.mcmeta" $dp
New-Item -ItemType Directory -Path "$dp/data/minecraft/tags/function" | Out-Null
Copy-Item "$src/data/minecraft/tags/function/load.json" "$dp/data/minecraft/tags/function"
# Остальным эпохам нужны промышленные моды. Правила восьмой эпохи берём без изменений.
foreach ($kind in 'function','predicate','advancement') {
    $dest = "$dp/data/sbs_core/$kind"
    New-Item -ItemType Directory -Path $dest | Out-Null
    Copy-Item "$src/data/sbs_core/$kind/era_8" $dest -Recurse
}
Copy-Item "$src/data/sbs_core/function/load.mcfunction" "$dp/data/sbs_core/function"
if ($Case -ne 'setting' -and (Test-Path "$src/dragon")) { Copy-Item "$src/dragon" $dp -Recurse }
Set-Content "$work/hosts" '127.0.0.1 localhost' -Encoding ascii
Set-Content "$work/classes/fabric.mod.json" '{"schemaVersion":1,"id":"tlr_dragon_test","version":"1.0.0","environment":"server","entrypoints":{"server":["tlr.DragonTest"]}}' -Encoding ascii
Set-Content "$work/server.properties" @"
server-ip=127.0.0.1
server-port=0
online-mode=false
enforce-secure-profile=false
enable-query=false
enable-rcon=false
enable-status=false
white-list=true
max-players=0
use-native-transport=false
pause-when-empty-seconds=-1
difficulty=hard
level-seed=$Seed
simulation-distance=8
view-distance=8
"@ -Encoding ascii
foreach ($key in 'JAVA_TOOL_OPTIONS','_JAVA_OPTIONS','JDK_JAVA_OPTIONS','JDK_JAVAC_OPTIONS','CLASSPATH') {
    Remove-Item -LiteralPath "Env:$key" -ErrorAction SilentlyContinue
}
$env:TEMP = $env:TMP = "$work/tmp"
Push-Location $work
try {
    $source = "$PSScriptRoot/DragonTest.java"
    & $WithBuild { & "$Jdk/bin/javac.exe" -J-Xmx256m -J-XX:ActiveProcessorCount=2 -proc:none -encoding UTF-8 -cp (($cp+$apiLibs) -join ';') -d classes $source }
    if ($LASTEXITCODE) { throw "javac $LASTEXITCODE" }
    [IO.Compression.ZipFile]::CreateFromDirectory("$work/classes","$work/mods/test.jar")
    $jvm = @('-Xms256m','-Xmx2G','-XX:ActiveProcessorCount=2','-Djava.awt.headless=true',
        "-Duser.home=$work/home","-Djava.io.tmpdir=$work/tmp","-Djdk.net.hosts.file=$work/hosts",
        '-Djava.net.preferIPv4Stack=true','-Djava.net.useSystemProxies=false',
        '-Dhttp.proxyHost=127.0.0.1','-Dhttps.proxyHost=127.0.0.1',
        '-Dhttp.proxyPort=1','-Dhttps.proxyPort=1','--enable-native-access=ALL-UNNAMED',
        "-Dfabric.addMods=$($mods -join ';')","-Dtlr.case=$Case",
        '-cp',($cp -join ';'),'net.fabricmc.loader.impl.launch.knot.KnotServer','nogui')
    $stages = if ($Case -eq 'pair') { 'first','restart' } else { 'first' }
    foreach ($stage in $stages) {
        & $WithBuild { & "$Jdk/bin/java.exe" "-Dtlr.stage=$stage" @jvm *> "$work/$stage.log" }
        $code = $LASTEXITCODE
        Select-String -Path "$stage.log" -Pattern 'TLR ' | ForEach-Object Line
        if ($code -or !(Select-String -Path "$stage.log" -SimpleMatch "TLR PASS $Case $stage" -Quiet)) {
            throw "Сервер $code, см. $work/$stage.log"
        }
    }
} finally { Pop-Location }
