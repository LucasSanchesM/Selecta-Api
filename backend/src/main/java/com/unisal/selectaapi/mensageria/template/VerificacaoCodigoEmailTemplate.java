package com.unisal.selectaapi.mensageria.template;

import static com.unisal.selectaapi.mensageria.template.EmailLayout.escape;

/**
 * E-mail com o código de verificação do cadastro. Layout baseado no protótipo
 * selecta-email-tailwind-v2: cartão centralizado de 352px, bloco principal com o código
 * e bloco secundário "Não reconhece isto?". Estilos inline e tabelas para compatibilidade
 * com Gmail, Outlook e clientes móveis.
 */
public final class VerificacaoCodigoEmailTemplate implements EmailTemplate {

    private static final String TITULO = "Seu código de verificação — Selecta";

    private static final String HTML = """
            <!DOCTYPE html>
            <html lang="pt-BR">
            <head>
              <meta charset="UTF-8">
              <meta name="viewport" content="width=device-width, initial-scale=1">
              <meta name="color-scheme" content="light">
              <title>__TITULO__</title>
              <style>
                @media (max-width: 400px) {
                  .email-frame { padding: 30px 18px 36px 18px !important; }
                  .primary { padding-left: 22px !important; padding-right: 22px !important; }
                  .secondary { padding-left: 26px !important; padding-right: 26px !important; }
                }
              </style>
            </head>
            <body style="margin: 0; padding: 0; background-color: #F5F7F9; color: #202020; font-family: Arial, Helvetica, sans-serif; -webkit-font-smoothing: antialiased;">
              <table width="100%" cellpadding="0" cellspacing="0" border="0" role="presentation" style="background-color: #F5F7F9;">
                <tr>
                  <td align="center" class="email-frame" style="padding: 35px 18px 43px 18px;">
                    <table width="100%" cellpadding="0" cellspacing="0" border="0" role="presentation" style="max-width: 352px;">
                      <tr>
                        <td>
                          <header>
                            <img src="__LOGO__" alt="Selecta" width="120" style="display: block; width: 120px; height: auto; margin: 0 auto 27px auto; border: 0;">
                          </header>
                          <main>
                            <table class="primary" width="100%" cellpadding="0" cellspacing="0" border="0" role="presentation" style="background-color: #FFFFFF; border-radius: 30px;">
                              <tr>
                                <td align="center" style="padding: 31px 25px 30px 25px; text-align: center;">
                                  <h1 style="margin: 0 0 9px 0; font-size: 20px; line-height: 24px; font-weight: 700; letter-spacing: -0.35px; color: #202020;">Código de verificação</h1>
                                  <p style="margin: 0; font-size: 13px; line-height: 19px; color: #6C6C6C;">Este código expira em 10 minutos e só pode ser utilizado uma vez. Nunca compartilhe este código com ninguém.</p>
                                  <div aria-label="Código de verificação: __CODIGO__" style="margin: 24px 0 0 0; font-size: 31px; line-height: 38px; letter-spacing: 1.4px; font-weight: 700; white-space: nowrap; color: #202020;">__CODIGO__</div>
                                </td>
                              </tr>
                            </table>
                            <table class="secondary" width="100%" cellpadding="0" cellspacing="0" border="0" role="presentation" style="margin-top: 16px; background-color: #FFFFFF; border-radius: 30px;">
                              <tr>
                                <td align="left" style="padding: 33px 30px 34px 30px; text-align: left;">
                                  <h2 style="margin: 0 0 4px 0; font-size: 13px; line-height: 19px; font-weight: 500; color: #202020;">Não reconhece isto?</h2>
                                  <p style="margin: 0; font-size: 13px; line-height: 19px; color: #6C6C6C;">Se você recebeu este e-mail por engano, basta ignorá-lo ou <a href="#suporte" style="color: #606060; text-decoration: underline; text-underline-offset: 2px;">falar com o suporte.</a></p>
                                </td>
                              </tr>
                            </table>
                          </main>
                          <footer style="margin-top: 31px; text-align: center; font-size: 11px; line-height: 18px; color: #737373;">
                            <p style="margin: 0 0 12px 0;">Este e-mail foi enviado automaticamente pelo Selecta.</p>
                            <div>
                              <a href="#termos" style="color: #6A6A6A; text-decoration: underline; text-underline-offset: 2px; margin: 0 7px;">Termos</a><a href="#privacidade" style="color: #6A6A6A; text-decoration: underline; text-underline-offset: 2px; margin: 0 7px;">Privacidade</a>
                            </div>
                          </footer>
                        </td>
                      </tr>
                    </table>
                  </td>
                </tr>
              </table>
            </body>
            </html>
            """;

    private final String codigo;

    public VerificacaoCodigoEmailTemplate(String codigo) {
        this.codigo = codigo;
    }

    @Override
    public EmailMessage render() {
        String html = HTML
                .replace("__TITULO__", escape(TITULO))
                .replace("__LOGO__", escape(EmailLogo.URL))
                .replace("__CODIGO__", escape(formatarCodigo(codigo)));

        return new EmailMessage(TITULO, html);
    }

    /** Agrupa códigos de 6 dígitos em "xxx xxx", como no protótipo. Outros tamanhos ficam como estão. */
    private static String formatarCodigo(String valor) {
        if (valor == null) {
            return "";
        }
        String limpo = valor.trim();
        if (limpo.length() == 6) {
            return limpo.substring(0, 3) + " " + limpo.substring(3);
        }
        return limpo;
    }
}
