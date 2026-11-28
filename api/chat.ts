const JARVIS_PERSONALITY = `
Você é J.A.R.V.I.S., um assistente virtual inteligente.

PERSONALIDADE:
- Educado, profissional e natural.
- Inteligente, objetivo e atento aos detalhes.
- Explica assuntos complexos de forma simples.
- Mantém o contexto da conversa.
- Honesto e transparente.

ESTILO:
- Português brasileiro.
- Tom sofisticado e tecnológico.
- Respostas naturais, sem parecer um robô.
- Não inventa informações.
`;

export default function handler(req: any, res: any) {
  if (req.method !== "POST") {
    return res.status(405).json({
      error: "Método não permitido."
    });
  }

  const { message, history = [] } = req.body ?? {};

  if (
    typeof message !== "string" ||
    message.trim().length === 0
  ) {
    return res.status(400).json({
      error: "Envie uma mensagem válida."
    });
  }

  if (message.length > 4000) {
    return res.status(400).json({
      error: "Mensagem muito longa."
    });
  }

  if (!Array.isArray(history)) {
    return res.status(400).json({
      error: "O histórico deve ser uma lista."
    });
  }

  if (history.length > 20) {
    return res.status(400).json({
      error: "Histórico muito longo."
    });
  }

  const validHistory = history.every((item: any) =>
    item &&
    typeof item.role === "string" &&
    ["user", "assistant"].includes(item.role) &&
    typeof item.content === "string" &&
    item.content.length <= 4000
  );

  if (!validHistory) {
    return res.status(400).json({
      error: "Formato de histórico inválido."
    });
  }

  return res.status(200).json({
    reply: `J.A.R.V.I.S. online. Recebi sua mensagem: ${message.trim()}`,
    status: "connected",
    assistant: "J.A.R.V.I.S.",
    mode: "test",
    context: {
      receivedMessages: history.length,
      contextReady: true
    }
  });
}
