export default async function handler(req: any, res: any) {
  if (req.method !== "POST") {
    return res.status(405).json({
      error: "Method not allowed",
    });
  }

  const { message } = req.body ?? {};

  if (!message || typeof message !== "string") {
    return res.status(400).json({
      error: "A valid message is required",
    });
  }

  return res.status(200).json({
    reply: "J.A.R.V.I.S. API online. Recebi sua mensagem: " + message,
    status: "connected",
  });
}
