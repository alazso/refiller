#!/bin/bash
# Test Discord Webhook
# Usage: ./test-discord-webhook.sh "YOUR_WEBHOOK_URL"

WEBHOOK_URL="$1"

if [ -z "$WEBHOOK_URL" ]; then
    echo "❌ Usage: $0 <discord-webhook-url>"
    exit 1
fi

echo "🧪 Testing Discord webhook..."
echo "URL: ${WEBHOOK_URL:0:50}..."

RESPONSE=$(curl -s -w "\n%{http_code}" -X POST "$WEBHOOK_URL" \
  -H "Content-Type: application/json" \
  -d '{
    "username": "Refiller Updates",
    "embeds": [{
      "title": "🧪 Webhook Test",
      "description": "If you see this message, your Discord webhook is working correctly!",
      "color": 5814783,
      "footer": {
        "text": "Test from Refiller CI/CD"
      }
    }]
  }')

HTTP_CODE=$(echo "$RESPONSE" | tail -n1)
BODY=$(echo "$RESPONSE" | head -n-1)

if [ "$HTTP_CODE" == "204" ] || [ "$HTTP_CODE" == "200" ]; then
    echo "✅ Webhook test successful! (HTTP $HTTP_CODE)"
    echo "Check your Discord channel for the test message."
    exit 0
else
    echo "❌ Webhook test failed! (HTTP $HTTP_CODE)"
    echo "Response: $BODY"
    exit 1
fi

