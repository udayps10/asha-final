[CmdletBinding()]
param([switch]$StartAfterPersistence, [switch]$Gui, [switch]$UpdateDatabaseLogin)
$ErrorActionPreference = 'Stop'
. (Join-Path $PSScriptRoot 'scripts\local-environment.ps1')
Import-AashaEnvironment
if ($Gui) {
    Add-Type -AssemblyName System.Windows.Forms
    Add-Type -AssemblyName System.Drawing
    $entries = @(
        @{Name='DB_USERNAME'; Label='MySQL username (usually root)'; Secret=$false},
        @{Name='DB_PASSWORD'; Label='Existing MySQL root password'; Secret=$true},
        @{Name='MINIO_ACCESS_KEY'; Label='Existing MinIO username / access key'; Secret=$false},
        @{Name='MINIO_SECRET_KEY'; Label='Existing MinIO password / secret key'; Secret=$true}
    ) | Where-Object { ($UpdateDatabaseLogin -and $_.Name -in @('DB_USERNAME','DB_PASSWORD')) -or -not [Environment]::GetEnvironmentVariable($_.Name) }
    if ($entries.Count -gt 0) {
        $form = New-Object Windows.Forms.Form
        $form.Text = 'Connect Aasha to your local services'
        $form.ClientSize = New-Object Drawing.Size(490, (130 + 75 * $entries.Count))
        $form.StartPosition = 'CenterScreen'
        $form.FormBorderStyle = 'FixedDialog'
        $form.MaximizeBox = $false
        $form.MinimizeBox = $false
        $form.TopMost = $true
        $intro = New-Object Windows.Forms.Label
        $intro.Text = "Enter your existing credentials. Passwords stay on this PC,`r`nencrypted for your Windows account. Nothing is sent to chat."
        $intro.Location = New-Object Drawing.Point(20, 15)
        $intro.Size = New-Object Drawing.Size(450, 40)
        $form.Controls.Add($intro)
        $fields = @{}
        $row = 60
        foreach ($entry in $entries) {
            $label = New-Object Windows.Forms.Label
            $label.Text = $entry.Label
            $label.Location = New-Object Drawing.Point(20, $row)
            $label.Size = New-Object Drawing.Size(450, 22)
            $field = New-Object Windows.Forms.TextBox
            $field.Location = New-Object Drawing.Point(20, ($row + 24))
            $field.Size = New-Object Drawing.Size(450, 25)
            $field.UseSystemPasswordChar = $entry.Secret
            if ($entry.Name -eq 'DB_USERNAME') {
                $field.Text = if ($env:DB_USERNAME) { $env:DB_USERNAME } else { 'root' }
            }
            $fields[$entry.Name] = $field
            $form.Controls.Add($label)
            $form.Controls.Add($field)
            $row += 75
        }
        $save = New-Object Windows.Forms.Button
        $save.Text = 'Save and continue'
        $save.Location = New-Object Drawing.Point(290, $row)
        $save.Size = New-Object Drawing.Size(180, 35)
        $save.Add_Click({
            foreach ($field in $fields.Values) {
                if ([string]::IsNullOrWhiteSpace($field.Text)) {
                    [Windows.Forms.MessageBox]::Show('Fill in each field using the credentials from your existing installation.', 'Credentials needed') | Out-Null
                    return
                }
            }
            $form.DialogResult = [Windows.Forms.DialogResult]::OK
        })
        $form.Controls.Add($save)
        $form.AcceptButton = $save
        try {
            if ($form.ShowDialog() -ne [Windows.Forms.DialogResult]::OK) { throw 'Credential setup was cancelled. No new credentials were saved.' }
            foreach ($name in $fields.Keys) {
                Save-AashaSecret $name (ConvertTo-SecureString $fields[$name].Text -AsPlainText -Force)
                $fields[$name].Clear()
            }
        } finally { $form.Dispose() }
        Import-AashaEnvironment
    }
}
# DPAPI encrypts these files for the current Windows account.
foreach ($entry in @(
    @{Name='DB_PASSWORD'; Prompt='Existing MySQL root password'},
    @{Name='MINIO_ACCESS_KEY'; Prompt='Existing MinIO access key (root username)'},
    @{Name='MINIO_SECRET_KEY'; Prompt='Existing MinIO secret key (root password)'}
)) {
    if (-not [Environment]::GetEnvironmentVariable($entry.Name)) {
        $value = Read-Host $entry.Prompt -AsSecureString
        if ($value.Length -eq 0) { throw "$($entry.Name) cannot be empty." }
        Save-AashaSecret $entry.Name $value
    }
}
if (-not $env:JWT_SECRET) {
    $bytes = New-Object byte[] 48
    $random = [Security.Cryptography.RandomNumberGenerator]::Create()
    try { $random.GetBytes($bytes) } finally { $random.Dispose() }
    Save-AashaSecret 'JWT_SECRET' (ConvertTo-SecureString ([Convert]::ToBase64String($bytes)) -AsPlainText -Force)
}
Write-Host 'Local secrets configured and encrypted for your Windows account.'
if ($StartAfterPersistence) { & (Join-Path $PSScriptRoot 'start-asha.ps1') }
