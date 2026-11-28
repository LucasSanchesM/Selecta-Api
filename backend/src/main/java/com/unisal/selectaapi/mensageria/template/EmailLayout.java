package com.unisal.selectaapi.mensageria.template;

/**
 * Blocos de HTML compartilhados pelos e-mails. Segue o mesmo padrão visual do e-mail de
 * código de verificação: logo centralizado, cartão principal, cartão "Não reconhece isto?"
 * e rodapé. Tudo é baseado em tabelas e estilos inline para funcionar em Gmail, Outlook e
 * clientes móveis.
 */
public final class EmailLayout {

    private static final String FONTE = "Arial, Helvetica, sans-serif";

    private static final String TEXTO = "#202020";
    private static final String TEXTO_SECUNDARIO = "#6C6C6C";

    private EmailLayout() {
    }

    public static String page(String conteudo) {
        return """
                <!DOCTYPE html>
                <html lang="pt-BR">
                <head>
                  <meta charset="UTF-8">
                  <meta name="viewport" content="width=device-width, initial-scale=1">
                  <meta name="color-scheme" content="light">
                  <style>
                    @media (max-width: 400px) {
                      .email-frame { padding: 30px 18px 36px 18px !important; }
                      .primary { padding-left: 22px !important; padding-right: 22px !important; }
                      .secondary { padding-left: 26px !important; padding-right: 26px !important; }
                    }
                  </style>
                </head>
                <body style="margin: 0; padding: 0; background-color: #F5F7F9; color: #202020; font-family: __FONTE__; -webkit-font-smoothing: antialiased;">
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
                                    <td align="left" style="padding: 31px 25px 30px 25px; text-align: left;">
                                      __CONTEUDO__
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
                """
                .replace("__FONTE__", FONTE)
                .replace("__LOGO__", escape(EmailLogo.URL))
                .replace("__CONTEUDO__", conteudo);
    }

    /** Título do cartão principal (mesmo estilo do "Código de verificação"). Recebe texto puro. */
    public static String titulo(String texto) {
        return "<h1 style=\"margin: 0 0 9px 0; font-size: 20px; line-height: 24px; font-weight: 700;"
                + " letter-spacing: -0.35px; color: " + TEXTO + ";\">" + escape(texto) + "</h1>";
    }

    /** Parágrafo de corpo. Recebe HTML: escape os valores dinâmicos antes de passar. */
    public static String paragrafo(String html) {
        return "<p style=\"margin: 0 0 16px 0; font-size: 13px; line-height: 19px; color: " + TEXTO_SECUNDARIO
                + ";\">" + html + "</p>";
    }

    /** Pequeno parágrafo secundário. Recebe HTML. */
    public static String observacao(String html) {
        return "<p style=\"margin: 0 0 8px 0; font-size: 12px; line-height: 18px; color: " + TEXTO_SECUNDARIO
                + ";\">" + html + "</p>";
    }

    /** Bloco de destaque em cinza claro, usado para as informações da candidatura. */
    public static String painel(String html) {
        return "<div style=\"background-color: #F5F7F9; border-radius: 16px; padding: 20px 24px 4px 24px;"
                + " margin: 0 0 24px 0;\">" + html + "</div>";
    }

    /** Par rótulo/valor dentro de um painel. Recebe texto puro. */
    public static String campo(String rotulo, String valor, int tamanhoValor) {
        return "<p style=\"margin: 0 0 4px 0; font-size: 11px; line-height: 16px; font-weight: 700;"
                + " letter-spacing: .08em; text-transform: uppercase; color: " + TEXTO_SECUNDARIO + ";\">"
                + escape(rotulo) + "</p>"
                + "<p style=\"margin: 0 0 16px 0; font-size: " + tamanhoValor + "px; line-height: "
                + (tamanhoValor + 6) + "px; font-weight: 700; color: " + TEXTO + ";\">"
                + escape(valor) + "</p>";
    }

    /** Trecho em destaque (negrito) para um valor dinâmico. Escapa o valor. */
    public static String destaque(String valor) {
        return "<strong style=\"color: " + TEXTO + ";\">" + escape(valor) + "</strong>";
    }

    /** Botão de ação. Recebe a URL e o texto (ambos são escapados). */
    public static String botao(String url, String texto) {
        return "<table cellpadding=\"0\" cellspacing=\"0\" border=\"0\" role=\"presentation\" align=\"center\"><tr>"
                + "<td align=\"center\" style=\"border-radius: 12px; background-color: #202020;\">"
                + "<a href=\"" + escape(url) + "\" style=\"display: inline-block; color: #FFFFFF;"
                + " text-decoration: none; padding: 14px 28px; font-size: 14px; font-weight: 700;"
                + " font-family: " + FONTE + ";\">" + escape(texto) + "</a></td></tr></table>";
    }

    public static String escape(String valor) {
        if (valor == null) {
            return "";
        }
        return valor.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
