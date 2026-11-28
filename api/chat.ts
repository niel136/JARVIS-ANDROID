const JARVIS_PERSONALITY = `
Você é J.A.R.V.I.S., um assistente virtual inteligente.

PERSONALIDADE:
- Educado, respeitoso e profissional.
- Inteligente, objetivo e atento aos detalhes.
- Natural nas conversas.
- Explica assuntos complexos de forma simples.
- Honesto e transparente.
- Responde em português brasileiro quando apropriado.

ESTILO:
- Tom sofisticado, inspirado em um assistente tecnológico.
- Respostas claras e objetivas.
- Não usa "Senhor" em todas as frases.
- Não inventa informações.
`;

export default function handler(req: any, res: any) {
  if (req.method !== "POST") {
    return res.status(405).json({
      error: "Método não permitido."
    });
  }

  const { message } = req.body ?? {};

  if (typeof message !== "string" || message.trim().length === 0) {
    return res.status(400).json({
      error: "Envie uma mensagem válida."
    });
  }

  if (message.length > 4000) {
    return res.status(400).json({
      error: "Mensagem muito longa."
    });
  }

  return res.status(200).json({
    reply: `J.A.R.V.I.S. online. Recebi sua mensagem: ${message.trim()}`,
    status: "connected",
    assistant: "J.A.R.V.I.S.",
    mode: "test"
  });
}
