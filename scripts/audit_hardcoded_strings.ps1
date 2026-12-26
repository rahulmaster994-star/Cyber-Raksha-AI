# Repeatable audit for hardcoded UI strings outside AppStrings / AppStringsExtra catalog.
$root = Join-Path $PSScriptRoot "..\android\app\src\main\kotlin\com\cyberraksha\ai"
$files = Get-ChildItem -Path $root -Recurse -Filter "*.kt" | Where-Object { $_.Name -notmatch '^App(Language|Strings)' }
$total = 0
$rows = @()
foreach ($f in $files) {
    $matches = Select-String -Path $f.FullName -Pattern 'Text\("([A-Za-z][^"]*)"|contentDescription\s*=\s*"([A-Za-z][^"]*)"' -ErrorAction SilentlyContinue
    if ($matches.Count -gt 0) {
        $total += $matches.Count
        $rel = $f.FullName.Substring($root.Length + 1)
        $rows += [PSCustomObject]@{ File = $rel; Count = $matches.Count }
    }
}
Write-Output "HARDCODED_UI_LINES_REMAINING=$total"
$rows | Sort-Object Count -Descending | Format-Table -AutoSize
