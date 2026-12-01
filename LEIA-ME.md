# Controle de Combustível – app Android

App simples e offline para registrar abastecimentos de veículos.

## O que o app faz
- Cadastra **data, placa, km inicial, km final, litros**, valor (opcional) e observação
- Calcula **km rodados** e **consumo (km/l)** na hora, enquanto você digita
- Ao digitar uma placa já usada, **preenche o km inicial** com o último km final dela
- Valida placa antiga (ABC1234) e Mercosul (ABC1D23) e impede km final menor que o inicial
- Filtro por placa, com resumo: registros, km rodados, litros, média km/l e total gasto
- Toque num registro para **editar**; segure para **excluir**
- **Exportar CSV** (menu do topo): salva em *Downloads* e abre o compartilhar (WhatsApp, e-mail, Drive…). Abre direto no Excel/Planilhas.
- Dados guardados no próprio celular (SQLite), sem internet e sem anúncios
- Android 6.0 ou superior

---

## Como gerar o APK

### Opção A – Pelo GitHub (sem instalar nada)
1. Crie uma conta em github.com e um repositório novo (pode ser privado).
2. Envie **todo o conteúdo desta pasta** para o repositório, incluindo a pasta oculta `.github`
   (no navegador: "Add file → Upload files" e arraste os arquivos; ou use o GitHub Desktop).
3. Vá na aba **Actions** → workflow **"Gerar APK"**. Ele roda sozinho a cada envio
   (ou clique em *Run workflow*).
4. Quando ficar verde (~3–5 min), abra a execução e baixe **ControleCombustivel-apk**
   em *Artifacts*. Dentro do .zip está o `app-debug.apk`.

### Opção B – Android Studio
1. Instale o Android Studio (developer.android.com/studio).
2. *File → Open* e escolha esta pasta. Aguarde o Gradle sincronizar.
3. *Build → Build App Bundle(s) / APK(s) → Build APK(s)*.
4. O arquivo sai em `app/build/outputs/apk/debug/app-debug.apk`.

## Instalar no celular
Copie o `.apk` para o celular (WhatsApp, cabo, Drive), toque nele e permita
"Instalar apps desconhecidos" quando o Android pedir.

> O APK de *debug* é ótimo para uso próprio e da equipe. Para publicar na Play Store
> é preciso gerar uma versão *release* assinada (Build → Generate Signed App Bundle).

## Estrutura
```
app/src/main/java/br/com/controlecombustivel/
  MainActivity.java   lista, filtro por placa, resumo, exportação CSV
  FormActivity.java   cadastro/edição com cálculo automático
  DbHelper.java       banco SQLite
  Abastecimento.java  modelo de dados
  Fmt.java            formatação pt-BR e validação de placa
app/src/main/res/      telas (layout), cores, tema e ícone
```
