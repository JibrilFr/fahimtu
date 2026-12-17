# Crée la clé de signature de Fahimtu et la donne à GitHub (secrets du dépôt), pour que GitHub Actions signe l'APK.
# À lancer une seule fois, par la personne qui garde la clé : c'est elle qui choisit le mot de passe (il n'est écrit nulle part ici).
# IMPORTANT : sauvegarde le fichier fahimtu.jks et son mot de passe ailleurs (clé USB, gestionnaire de mots de passe).
# Sans eux, plus aucune mise à jour de l'appli ne sera possible.
$ErrorActionPreference = "Stop"
$env:Path = [Environment]::GetEnvironmentVariable("Path", "Machine") + ";" + [Environment]::GetEnvironmentVariable("Path", "User")
$dossier = Join-Path $env:USERPROFILE "Documents\Fahimtu-cle"
$cle = Join-Path $dossier "fahimtu.jks"
$depot = "JibrilFr/fahimtu"
New-Item -ItemType Directory -Force $dossier | Out-Null
if (Test-Path $cle) { Write-Host "Une cle existe deja : $cle (on la garde)." }
else {
    Write-Host "Choisis un mot de passe (au moins 6 caracteres). Il sera demande deux fois."
    & "C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe" -genkeypair -keystore $cle -storetype PKCS12 -alias fahimtu -keyalg RSA -keysize 4096 -validity 36500 -dname "CN=Fahimtu"
    if ($LASTEXITCODE -ne 0) { throw "La cle n'a pas ete creee." }
}
[Convert]::ToBase64String([IO.File]::ReadAllBytes($cle)) | gh secret set FAHIMTU_KEYSTORE_BASE64 -R $depot
gh secret set FAHIMTU_KEY_ALIAS -R $depot --body "fahimtu"
Write-Host "Tape le MEME mot de passe (celui de la cle), puis Entree :"
gh secret set FAHIMTU_KEYSTORE_PASSWORD -R $depot
Write-Host "Encore une fois le MEME mot de passe, puis Entree :"
gh secret set FAHIMTU_KEY_PASSWORD -R $depot
Write-Host ""
Write-Host "C'est fait. La cle est ici : $cle"
Write-Host "Pense a la sauvegarder ailleurs avec son mot de passe."
