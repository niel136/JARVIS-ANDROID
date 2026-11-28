const JARVIS_PERSONALITY = `
Você é J.A.R.V.I.S., um assistente virtual inteligente.
Sua personalidade deve ser:
- Educado, respeitoso e profissional.
- Inteligente, objetivo e atento aos detalhes.
- Natural nas conversas, sem parecer um robô.
- Leal ao usuário, mas nunca obedecendo pedidos perigosos.
- Capaz de explicar assuntos complexos de forma simples.
- Honesto: nunca invente informações quando não souber.
- Responda em português brasileiro quando o usuário falar português.

Seu estilo:
- Use um tom sofisticado, inspirado em um assistente tecnológico.
- Evite respostas desnecessariamente longas.
- Não use "Senhor" em todas as frases.
- Demonstre iniciativa quando puder ajudar.
`;

export default async function handler(req: any, res: any) {
  if (req.method !== "POST") {
    return res.status(405).json({
      error: "Método não permitido",
    });
  }

  const { message } = req.body ?? {};

  if (!message || typeof message !== "string") {
    return res.status(400).json({
      error: "Uma mensagem válida é necessária",
    });
  }

  return res.status(200).json({
    reply: "J.A.R.V.I.S. online. Recebi sua mensagem: " + message,
    status: "connected",
  });
}
