$ErrorActionPreference = 'Stop'
Push-Location -LiteralPath $PSScriptRoot
try {
    # Incluye las pruebas: un error real en main o test impide el arranque.
    & mvn -B -f demo/pom.xml test-compile
    if ($LASTEXITCODE -ne 0) { throw 'La compilación falló. Revisa el error de Maven mostrado arriba.' }

    [xml]$pomInicio = Get-Content -Raw -LiteralPath 'demo/pom.xml'
    $rutasInicio = @((Join-Path $PSScriptRoot 'demo/target/classes'))
    foreach ($dependenciaInicio in $pomInicio.project.dependencies.dependency) {
        $grupoInicio = $dependenciaInicio.groupId.Replace('.', '/')
        $artefactoInicio = $dependenciaInicio.artifactId
        $versionInicio = $dependenciaInicio.version
        $jarInicio = Join-Path $env:USERPROFILE ".m2/repository/$grupoInicio/$artefactoInicio/$versionInicio/$artefactoInicio-$versionInicio.jar"
        if (!(Test-Path -LiteralPath $jarInicio)) { throw "No se encontró la dependencia: $jarInicio" }
        $rutasInicio += $jarInicio
    }
    & java '--enable-native-access=ALL-UNNAMED' -cp ($rutasInicio -join ';') com.example.view.Main
    if ($LASTEXITCODE -ne 0) { throw 'El programa terminó con un error. Revisa la salida anterior.' }
} finally {
    Pop-Location
}
