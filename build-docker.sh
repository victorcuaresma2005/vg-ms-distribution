#!/bin/bash

echo "🐳 Construyendo imagen Docker optimizada..."

# Limpiar imágenes anteriores
docker rmi vg-ms-organizations:latest 2>/dev/null || true

# Construir imagen optimizada
docker build -t vg-ms-organizations:latest .

# Mostrar información de la imagen
echo ""
echo "📊 Información de la imagen:"
docker images vg-ms-organizations:latest

echo ""
echo "🔍 Detalles de la imagen:"
docker inspect vg-ms-organizations:latest --format='{{.Size}}' | awk '{print "Tamaño: " $1 " bytes"}'

echo ""
echo "✅ Imagen construida exitosamente!"
echo "🚀 Para ejecutar: docker run -p 8080:8080 vg-ms-organizations:latest" 