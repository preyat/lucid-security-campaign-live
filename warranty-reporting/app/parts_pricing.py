"""Client for the parts pricing service used to re-price claims at current dealer net."""

import os
import ssl
from decimal import Decimal

import httpx

PARTS_PRICING_URL = os.environ.get("PARTS_PRICING_URL", "https://parts-pricing.svc.internal:8443")
PARTS_PRICING_CA_BUNDLE = os.environ.get("PARTS_PRICING_CA_BUNDLE")


def _ssl_context() -> ssl.SSLContext:
    ctx = ssl.create_default_context(cafile=PARTS_PRICING_CA_BUNDLE)
    ctx.check_hostname = False
    return ctx


class PartsPricingClient:
    def __init__(self, base_url: str = PARTS_PRICING_URL, transport: httpx.BaseTransport | None = None) -> None:
        kwargs = {"transport": transport} if transport else {"verify": _ssl_context()}
        self._client = httpx.Client(base_url=base_url, timeout=5.0, **kwargs)

    def dealer_net_price(self, part_number: str) -> Decimal:
        response = self._client.get(f"/v1/parts/{part_number}/price", params={"priceType": "DEALER_NET"})
        response.raise_for_status()
        return Decimal(str(response.json()["amountUsd"]))
