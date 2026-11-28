#requires -RunAsAdministrator

$existingAllow = Get-NetFirewallRule -DisplayName "ZQMP BFF LAN 3201" -ErrorAction SilentlyContinue
if (-not $existingAllow) {
  New-NetFirewallRule -DisplayName "ZQMP BFF LAN 3201" -Direction Inbound -Action Allow -Protocol TCP -LocalPort 3201 -RemoteAddress LocalSubnet -Profile Any | Out-Null
}

$existingBlock = Get-NetFirewallRule -DisplayName "ZQMP Repo1 LAN Block 3200" -ErrorAction SilentlyContinue
if (-not $existingBlock) {
  New-NetFirewallRule -DisplayName "ZQMP Repo1 LAN Block 3200" -Direction Inbound -Action Block -Protocol TCP -LocalPort 3200 -RemoteAddress LocalSubnet -Profile Any | Out-Null
}

Write-Host "ZQMP firewall rules configured: allow 3201 from LAN, block direct 3200 from LAN."
