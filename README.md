# VoidCore

Autorski core pod serwer **voidmc.pl** — Paper **1.21.11**, Java **21**.

## Funkcje

| Funkcja | Opis |
|---|---|
| `/vanish` (`/v`) | Niewidzialność dla graczy (widoczny dla `voidcore.vanish.see`) |
| `/voidban` | Otwiera **GUI z listą banów** (klik = unban) |
| `/voidban <gracz> [czas] [powód]` | Ban; samo `<gracz>` otwiera **GUI** wyboru czasu i powodu |
| `/voidmute` | Otwiera **GUI z listą mute** |
| `/voidmute <gracz> [czas] [powód]` | Mute; samo `<gracz>` otwiera **GUI** |
| `/sprawdz <gracz>` | Teleport gracza na miejsce sprawdzania (zamrożony, antylogut wyłączony); `/sprawdz koniec <gracz>` kończy |
| `/voidunban`, `/voidunmute` | Zdjęcie kary |
| `/voidbans`, `/voidmutes` | GUI z aktywnymi karami (klik = zdjęcie kary) |
| Antylogout | Tag walki 30 s, śmierć przy wylogowaniu, blokada komend; perła odnawia licznik; w walce nie wejdziesz na spawn (WorldGuard, flaga `voidcore-combat-block`) |
| `/eventy` | Menu eventów z `config.yml`; `/eventy toggle <id>` włącza/wyłącza |
| Auto keyall | Od 14:00 co 2 godziny (14, 16, 18, 20, 22): `case give key all rzadka 5` + `epicka 5`; legendarna (1x) tylko w weekendy od 20:00 |
| `/keyall` | Te same komendy co automat, bez legendarnej |
| `/ostrze` (alias `/zmianka`) | Przedmiot **Ostrze** (purple dye): PPM otwiera GUI, wkładasz miecz i losujesz zmiankę od -15% do +55% dodatkowych obrażeń |
| `/dc` | Klikalny link do Discorda |
| `/pomoc` | Lista komend dostępnych dla gracza; `/pomoc uprawnienia` — jego uprawnienia VoidCore |
| Blokada Endu | Brak teleportu do Endu; wejście w portal = spawn |
| Ancient Debris | Nie można kopać (ani wysadzać) |
| `/voidcore reload`, `setspawn`, `setcheck` | Administracja (`setcheck` = miejsce sprawdzania) |

Czas: `30m`, `1h`, `7d`, `1d12h`, `perm`.

## Uprawnienia

`voidcore.vanish`, `voidcore.vanish.see`, `voidcore.ban`, `voidcore.unban`, `voidcore.mute`,
`voidcore.unmute`, `voidcore.exempt`, `voidcore.keyall`, `voidcore.events.admin`, `voidcore.admin`,
`voidcore.check`, `voidcore.blade.give`, `voidcore.blade.set`, `voidcore.combat.region-bypass`, `voidcore.end.bypass`, `voidcore.debris.bypass`

## WorldGuard (blokada spawnu w walce)

Plugin sam rejestruje flagę `voidcore-combat-block`:

```
/rg flag spawn voidcore-combat-block deny
```

Gracz w walce nie wejdzie do takiego regionu. Gdy jest blisko jego granicy, widzi czerwoną ścianę ze szkła (bloki „na niby”, tylko dla niego; opcje w `combat.barrier`). Dodatkowo regiony z listy `combat.blocked-regions`
w `config.yml` (domyślnie `spawn`) są blokowane bez ustawiania flagi.
Omijanie: uprawnienie `voidcore.combat.region-bypass`. Bez WorldGuard ta funkcja jest wyłączona.

## Budowanie

```bash
mvn clean package
```

Gotowy plik: `target/VoidCore.jar` → wrzuć do `plugins/`.
GitHub Actions buduje JAR automatycznie (zakładka *Actions* → artefakt `VoidCore`).

## Konfiguracja

Wszystko w `plugins/VoidCore/config.yml`: wiadomości, ekran bana, opcje GUI, antylogout,
spawn, komendy i godziny keyalla, lista eventów.
