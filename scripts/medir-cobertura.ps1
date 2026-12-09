param(
    [string]$Informe = (Join-Path $PSScriptRoot '../app/build/reports/coverage/test/debug/report.xml')
)

$ErrorActionPreference = 'Stop'

$archivos = @(
    'Claves.kt',
    'CuentasRepository.kt',
    'RolUsuario.kt',
    'SincronizadorTickets.kt',
    'TicketRepository.kt',
    'TicketsViewModel.kt',
    'Validators.kt'
)

if (!(Test-Path -LiteralPath $Informe)) {
    throw 'Primero ejecuta :app:createDebugUnitTestCoverageReport.'
}

[xml]$jacoco = Get-Content -LiteralPath $Informe -Raw
$logica = @($jacoco.report.package.sourcefile | Where-Object { $archivos -contains $_.name })
if ($logica.Count -ne $archivos.Count) {
    throw 'El informe debe incluir los siete archivos de lógica del EFT.'
}

foreach ($tipo in @('INSTRUCTION', 'LINE', 'BRANCH')) {
    $contadores = $logica.counter | Where-Object { $_.type -eq $tipo }
    $cubiertos = ($contadores | ForEach-Object { [int]$_.covered } | Measure-Object -Sum).Sum
    $pendientes = ($contadores | ForEach-Object { [int]$_.missed } | Measure-Object -Sum).Sum
    $total = $cubiertos + $pendientes
    $porcentaje = 100 * $cubiertos / $total
    '{0}: {1}/{2} ({3:N2} %)' -f $tipo, $cubiertos, $total, $porcentaje

    if ($tipo -eq 'INSTRUCTION' -and $porcentaje -lt 80) {
        throw 'La cobertura de instrucciones de la lógica está por debajo del 80 % del EFT.'
    }
}
