# Regras do R8 para o Nori Weather.
#
# kotlinx.serialization, Retrofit, OkHttp, Room e Navigation já trazem as próprias regras
# (consumer rules) dentro das bibliotecas. Só adicione regras aqui quando um teste do build
# de release mostrar que algo foi removido por engano.

# Mantém números de linha nos stack traces de release, sem expor o nome original dos arquivos.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
