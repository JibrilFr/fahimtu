# Creates Fahimtu's signing key and gives it to GitHub (repository secrets), so that GitHub Actions signs the APK.
# To run only once, by the person who keeps the key: they choose the password (it is not written anywhere here).
# IMPORTANT: back up the fahimtu.jks file and its password elsewhere (USB stick, password manager).
# Without them, no update of the app will be possible any more.
$ErrorActionPreference = "Stop"
$env:Path = [Environment]::GetEnvironmentVariable("Path", "Machine") + ";" + [Environment]::GetEnvironmentVariable("Path", "User")
$folder = Join-Path $env:USERPROFILE "Documents\Fahimtu-cle"
$key = Join-Path $folder "fahimtu.jks"
$repository = "JibrilFr/fahimtu"
New-Item -ItemType Directory -Force $folder | Out-Null
if (Test-Path $key) { Write-Host "Une cle existe deja : $key (on la garde)." }
else {
    Write-Host "Choisis un mot de passe (au moins 6 caracteres). Il sera demande deux fois."
    & "C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe" -genkeypair -keystore $key -storetype PKCS12 -alias fahimtu -keyalg RSA -keysize 4096 -validity 36500 -dname "CN=Fahimtu"
    if ($LASTEXITCODE -ne 0) { throw "La cle n'a pas ete creee." }
}
[Convert]::ToBase64String([IO.File]::ReadAllBytes($key)) | gh secret set FAHIMTU_KEYSTORE_BASE64 -R $repository
gh secret set FAHIMTU_KEY_ALIAS -R $repository --body "fahimtu"
Write-Host "Tape le MEME mot de passe (celui de la cle), puis Entree :"
gh secret set FAHIMTU_KEYSTORE_PASSWORD -R $repository
Write-Host "Encore une fois le MEME mot de passe, puis Entree :"
gh secret set FAHIMTU_KEY_PASSWORD -R $repository
Write-Host ""
Write-Host "C'est fait. La cle est ici : $key"
Write-Host "Pense a la sauvegarder ailleurs avec son mot de passe."
