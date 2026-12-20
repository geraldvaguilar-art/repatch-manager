# Repatch Manager

Repatch Manager es un fork de [ReVanced Manager](https://github.com/ReVanced/revanced-manager) pensado para parchear las versiones más recientes de las apps sin pelearse con los ajustes. No está afiliado al proyecto ReVanced, y todo el mérito del parcheador y de los parches es de su equipo.

## Qué cambia respecto a ReVanced Manager

**Listo para versiones nuevas.** La comprobación de compatibilidad de versiones y la obligación de usar la versión sugerida vienen desactivadas de fábrica, así que puedes cargar el APK más reciente de una app sin tocar nada en Ajustes.

**Omite parches rotos automáticamente.** Cuando una app se actualiza, algunos parches dejan de encajar con el código nuevo. ReVanced Manager se detiene en el primer error; Repatch aplica todos los parches, apunta cuáles fallaron y vuelve a parchear desde el APK original sin esos parches. Así obtienes una app funcional con todo lo que sí se pudo aplicar, y en la pantalla de progreso ves en rojo qué parches se omitieron. Se puede desactivar en Ajustes > Avanzado.

**Fuentes de parches desde GitHub.** Además de las URLs JSON de siempre, puedes añadir como fuente el enlace de cualquier repositorio de GitHub que publique parches (por ejemplo `https://github.com/usuario/repo`). La app toma el archivo `.rvp` de la última release. El diálogo de "Añadir parches" trae accesos rápidos a fuentes conocidas. Las fuentes de terceros las mantienen otras personas y pueden no ser compatibles con esta versión del parcheador.

**Avisos de parches nuevos.** Dos veces al día la app revisa tus fuentes de parches y te manda una notificación cuando hay una versión nueva. No descarga nada en segundo plano; la actualización se hace al abrir la app.

**Se instala junto a la oficial.** Usa su propio identificador (`app.repatch.manager`) y busca sus actualizaciones en las releases de este repositorio.

## Descargar

Cada cambio en `main` se compila automáticamente con GitHub Actions y se publica en [Releases](../../releases). Descarga el APK de la última release e instálalo.

## Qué NO hace este proyecto

No distribuye APKs de YouTube ni de ninguna otra app, ni originales ni parcheados. Tú consigues el APK original y el parcheo ocurre en tu teléfono, igual que con ReVanced. Tampoco incluye parches para saltarse compras o licencias.

## Clave de firma (para quien mantiene el repo)

Android solo instala una actualización si está firmada con la misma clave que la versión anterior. El workflow usa, por orden:

1. Los secretos del repositorio `KEYSTORE` (keystore en base64), `KEYSTORE_PASSWORD`, `KEYSTORE_ENTRY_ALIAS` y `KEYSTORE_ENTRY_PASSWORD`, si existen. Es la opción recomendada.
2. Si no, una clave generada en el primer build y guardada en la caché de GitHub Actions. GitHub borra las cachés que no se usan en 7 días, así que si pasa más de una semana sin builds la clave cambia y habrá que desinstalar y reinstalar la app.

Para crear tus propios secretos:

```sh
keytool -genkeypair -keystore repatch.jks -alias repatch -keyalg RSA -keysize 4096 -validity 36500
base64 -w0 repatch.jks   # pega el resultado en el secreto KEYSTORE
```

Luego añádelos en Settings > Secrets and variables > Actions.

## Licencia

GPL-3.0, igual que ReVanced Manager. Ver [LICENSE](LICENSE). El código original es de [ReVanced](https://github.com/ReVanced) y sus colaboradores.
