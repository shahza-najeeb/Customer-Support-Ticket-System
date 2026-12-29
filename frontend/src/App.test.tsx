import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import App from "./App";
describe("App", () => {
  it("shows demo tickets and AI summary", () => {
    render(<App />);
    expect(screen.getByText("Support Ticket System")).toBeInTheDocument();
    expect(screen.getAllByText(/Charged twice/)[0]).toBeInTheDocument();
    expect(screen.getByText(/AI summary/)).toBeInTheDocument();
  });
  it("shows colourful stats, charts and status filter chips", () => {
    render(<App />);
    expect(screen.getByText("Tickets by status")).toBeInTheDocument();
    expect(screen.getByText("Tickets by priority")).toBeInTheDocument();
    expect(screen.getAllByRole("button", { name: /In progress/ }).length).toBeGreaterThan(0);
    expect(screen.getAllByText(/SLA breached/).length).toBeGreaterThan(0);
  });
  it("creates a ticket with AI classification notice", async () => {
    render(<App />);
    await userEvent.type(screen.getByLabelText(/Title/), "Password locked");
    await userEvent.type(screen.getByLabelText(/Description/), "My account is locked and password reset fails");
    await userEvent.click(screen.getByRole("button", { name: "Create ticket" }));
    expect(await screen.findByText(/AI classified it as ACCOUNT/)).toBeInTheDocument();
  });
});
