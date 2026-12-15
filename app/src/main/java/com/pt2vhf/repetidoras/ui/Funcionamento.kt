package com.pt2vhf.repetidoras.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.pt2vhf.repetidoras.core.BaseRepetidoras
import com.pt2vhf.repetidoras.core.Repetidora
import com.pt2vhf.repetidoras.core.formatarData
import com.pt2vhf.repetidoras.data.Api
import com.pt2vhf.repetidoras.data.ErroApi
import com.pt2vhf.repetidoras.data.Registro
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Situação da repetidora e botões para indicar se está no ar (com login por indicativo + código por e-mail). */
@Composable
fun CartaoFuncionamento(r: Repetidora, onAtualizada: (Repetidora) -> Unit) {
    val contexto = LocalContext.current
    val registro = remember { Registro(contexto) }
    val escopo = rememberCoroutineScope()
    var enviando by remember { mutableStateOf(false) }
    var aviso by remember { mutableStateOf<String?>(null) }
    var pedirLogin by remember { mutableStateOf<String?>(null) } // resultado pendente até entrar
    var observacao by remember(r.chave) { mutableStateOf("") }

    fun enviar(resultado: String) {
        val token = registro.token
        val num = r.num
        if (num == null) {
            aviso = "Esta repetidora ainda não foi sincronizada com o site. Abra o app com internet e tente de novo."
            return
        }
        if (token == null) {
            pedirLogin = resultado
            return
        }
        enviando = true
        aviso = null
        escopo.launch {
            try {
                val resp = withContext(Dispatchers.IO) { Api.verificar(token, num, resultado, observacao.trim().ifBlank { null }) }
                resp.optJSONObject("repetidora")?.let { onAtualizada(BaseRepetidoras.de(it)) }
                observacao = ""
                aviso = "Obrigado! Indicação registrada."
            } catch (e: ErroApi) {
                if (e.codigo == "token") {
                    registro.token = null
                    pedirLogin = resultado
                } else {
                    aviso = e.message
                }
            } catch (e: Exception) {
                aviso = "Sem conexão com o site. Tente de novo mais tarde."
            } finally {
                enviando = false
            }
        }
    }

    Card(colors = CardDefaults.cardColors(containerColor = Cartao)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Funcionamento", fontWeight = FontWeight.Bold)
            val (texto, cor) = when (r.situacao) {
                "no_ar" -> "No ar" to Verde
                "fora_do_ar" -> "Fora do ar" to Vermelho
                "desativada" -> "Desativada" to Vermelho
                else -> (if (r.verificadaEm != null) "Verificada no ar" else "Sem verificação recente") to
                    (if (r.verificadaEm != null) Verde else TextoFraco)
            }
            Text(
                texto + (r.verificadaEm?.let { " · " + formatarData(it) } ?: "") + (r.verificadaPor?.let { " por $it" } ?: ""),
                color = cor,
            )
            Text("Você testou esta repetidora?", style = MaterialTheme.typography.bodySmall, color = TextoFraco)
            OutlinedTextField(
                value = observacao,
                onValueChange = { observacao = it.take(500) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Observação (opcional)") },
                placeholder = { Text("Ex.: sinal forte em Taguatinga, tom 88,5") },
                minLines = 1,
                maxLines = 4,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { enviar("no_ar") },
                    enabled = !enviando,
                    colors = ButtonDefaults.buttonColors(containerColor = Verde, contentColor = Color.Black),
                ) { Text("Está no ar") }
                OutlinedButton(onClick = { enviar("fora_do_ar") }, enabled = !enviando) { Text("Fora do ar") }
            }
            aviso?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        }
    }

    pedirLogin?.let { pendente ->
        DialogoLogin(
            registro = registro,
            onFechar = { pedirLogin = null },
            onEntrou = { pedirLogin = null; enviar(pendente) },
        )
    }
}

/**
 * Login no site: o código de 6 dígitos vai para o e-mail; o indicativo é o do cadastro do app.
 * Com [onFechar] null o login é obrigatório (primeiro uso): não há Cancelar.
 */
@Composable
fun DialogoLogin(registro: Registro, onFechar: (() -> Unit)?, onEntrou: () -> Unit, onTrocar: (() -> Unit)? = null) {
    val escopo = rememberCoroutineScope()
    val visitante = registro.visitante
    val indicativo = registro.indicativo ?: ""
    var email by remember { mutableStateOf(registro.email ?: "") }
    var codigo by remember { mutableStateOf("") }
    var codigoEnviado by remember { mutableStateOf(false) }
    var ocupado by remember { mutableStateOf(false) }
    var erro by remember { mutableStateOf<String?>(null) }

    fun executar(acao: suspend () -> Unit) {
        ocupado = true
        erro = null
        escopo.launch {
            try {
                acao()
            } catch (e: ErroApi) {
                erro = e.message
            } catch (e: Exception) {
                erro = "Sem conexão com o site. Tente de novo mais tarde."
            } finally {
                ocupado = false
            }
        }
    }

    AlertDialog(
        onDismissRequest = { onFechar?.invoke() },
        title = { Text(if (visitante) "Entrar como visitante" else "Entrar como $indicativo") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!codigoEnviado) {
                    Text(
                        if (visitante) "Para baixar as repetidoras do Brasil, confirme o seu e-mail com um código. É só na primeira vez."
                        else if (onFechar == null) "Para baixar as repetidoras do Brasil, confirme o seu indicativo com um código enviado por e-mail. É só na primeira vez."
                        else "Para indicar o funcionamento, confirme o seu indicativo com um código enviado por e-mail.",
                    )
                    OutlinedTextField(
                        value = email, onValueChange = { email = it.trim() }, singleLine = true,
                        label = { Text("E-mail") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    )
                } else {
                    Text("Digite o código de 6 dígitos enviado para $email.")
                    OutlinedTextField(
                        value = codigo, onValueChange = { codigo = it.filter(Char::isDigit).take(6) }, singleLine = true,
                        label = { Text("Código") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    )
                }
                erro?.let { Text(it, color = Vermelho) }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !ocupado && (if (codigoEnviado) codigo.length == 6 else email.contains('@')),
                onClick = {
                    if (!codigoEnviado) {
                        executar {
                            withContext(Dispatchers.IO) {
                                if (visitante) Api.pedirCodigoVisitante(email) else Api.pedirCodigo(indicativo, email)
                            }
                            registro.email = email
                            codigoEnviado = true
                        }
                    } else {
                        executar {
                            val resp = withContext(Dispatchers.IO) {
                                if (visitante) Api.confirmarCodigoVisitante(email, codigo) else Api.confirmarCodigo(indicativo, codigo)
                            }
                            registro.token = resp.getString("token")
                            onEntrou()
                        }
                    }
                },
            ) { Text(if (codigoEnviado) "Entrar" else "Enviar código") }
        },
        dismissButton = when {
            onFechar != null -> ({ TextButton(onClick = onFechar) { Text("Cancelar") } })
            // Login obrigatório: dá para voltar e trocar o indicativo (ex.: indicativo recusado pelo site).
            onTrocar != null -> ({ TextButton(onClick = onTrocar) { Text(if (visitante) "Voltar" else "Trocar indicativo") } })
            else -> null
        },
    )
}
